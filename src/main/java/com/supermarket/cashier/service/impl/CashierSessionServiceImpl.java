package com.supermarket.cashier.service.impl;

import com.supermarket.cashier.dto.request.CloseSessionRequest;
import com.supermarket.cashier.dto.request.OpenSessionRequest;
import com.supermarket.cashier.dto.response.CashierSessionResponse;
import com.supermarket.cashier.entity.CashierSession;
import com.supermarket.cashier.entity.SessionStatus;
import com.supermarket.cashier.mapper.CashierSessionMapper;
import com.supermarket.cashier.repository.CashierSessionRepository;
import com.supermarket.cashier.service.CashierSessionService;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.exception.UnauthorizedOperationException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.entity.Role;
import com.supermarket.employee.repository.EmployeeRepository;
import com.supermarket.sale.entity.PaymentMethod;
import com.supermarket.sale.repository.SaleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class CashierSessionServiceImpl implements CashierSessionService {

    private final CashierSessionRepository sessionRepository;
    private final EmployeeRepository employeeRepository;
    private final SaleRepository saleRepository;
    private final CashierSessionMapper sessionMapper;

    @Override
    @Transactional
    public CashierSessionResponse openSession(String username, OpenSessionRequest request) {
        Employee employee = employeeRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + username));

        if (sessionRepository.existsByEmployeeIdAndStatus(employee.getId(), SessionStatus.OPEN)) {
            log.warn("Session open blocked: employee='{}' already has an open session", username);
            throw new BusinessValidationException(
                    "Employee already has an open session. Close it before opening a new one.");
        }

        CashierSession session = new CashierSession();
        session.setEmployee(employee);
        session.setOpenedAt(LocalDateTime.now());
        session.setOpeningCash(request.getOpeningCash());
        session.setStatus(SessionStatus.OPEN);

        CashierSession saved;
        try {
            saved = sessionRepository.saveAndFlush(session);
        } catch (DataIntegrityViolationException ex) {
            // A concurrent request opened a session first - rejected by the single-open-session unique index
            log.warn("Session open blocked by concurrent request: employee='{}'", username);
            throw new BusinessValidationException(
                    "Employee already has an open session. Close it before opening a new one.");
        }
        log.info("Session opened: id={}, employee={}", saved.getId(), username);
        return sessionMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public CashierSessionResponse closeSession(Long sessionId, String username, CloseSessionRequest request) {
        Employee caller = employeeRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + username));

        // Locked so no sale can be added to the session while its cash totals are computed
        CashierSession session = sessionRepository.findByIdForUpdate(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found with id: " + sessionId));

        boolean isOwner = session.getEmployee().getId().equals(caller.getId());
        if (!isOwner && caller.getRole() != Role.ADMIN) {
            log.warn("Session close denied: employee='{}' attempted to close session id={} owned by employee id={}",
                    username, sessionId, session.getEmployee().getId());
            throw new UnauthorizedOperationException("You can only close your own cashier session");
        }

        if (session.getStatus() == SessionStatus.CLOSED) {
            log.warn("Session close blocked: session id={} is already closed", sessionId);
            throw new BusinessValidationException("Session is already closed");
        }

        session.setClosingCash(request.getClosingCash());
        session.setClosedAt(LocalDateTime.now());
        session.setStatus(SessionStatus.CLOSED);
        CashierSession saved = sessionRepository.save(session);

        // Rule #10: calculate expected cash from all CASH-payment sales in this session
        BigDecimal cashSalesTotal = saleRepository.findBySessionId(sessionId).stream()
                .filter(s -> s.getPaymentMethod() == PaymentMethod.CASH)
                .map(com.supermarket.sale.entity.Sale::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal expectedClosingCash = saved.getOpeningCash().add(cashSalesTotal);

        log.info("Session closed: id={}, closedBy={}, expected={}, actual={}",
                sessionId, username, expectedClosingCash, request.getClosingCash());

        return sessionMapper.toResponse(saved).toBuilder()
                .expectedClosingCash(expectedClosingCash)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public CashierSessionResponse findById(Long id) {
        return sessionRepository.findById(id)
                .map(sessionMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public CashierSessionResponse findActiveSession(String username) {
        Employee employee = employeeRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + username));

        return sessionRepository.findByEmployeeIdAndStatus(employee.getId(), SessionStatus.OPEN)
                .map(sessionMapper::toResponse)
                .orElseThrow(() -> {
                    log.debug("No active session for employee='{}'", username);
                    return new BusinessValidationException("No open session found for employee: " + username);
                });
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<CashierSessionResponse> findAll(Pageable pageable) {
        return PagedResponse.of(sessionRepository.findAll(pageable).map(sessionMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<CashierSessionResponse> findByEmployee(Long employeeId, Pageable pageable) {
        return PagedResponse.of(sessionRepository.findByEmployeeId(employeeId, pageable).map(sessionMapper::toResponse));
    }
}
