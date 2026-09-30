package com.supermarket.customer.service.impl;

import com.supermarket.cashier.entity.CashierSession;
import com.supermarket.cashier.repository.CashierSessionRepository;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.customer.dto.request.CreateLedgerEntryRequest;
import com.supermarket.customer.dto.response.CustomerLedgerResponse;
import com.supermarket.customer.entity.Customer;
import com.supermarket.customer.entity.CustomerLedger;
import com.supermarket.customer.entity.LedgerTransactionType;
import com.supermarket.customer.mapper.CustomerLedgerMapper;
import com.supermarket.customer.repository.CustomerLedgerRepository;
import com.supermarket.customer.repository.CustomerRepository;
import com.supermarket.customer.service.CustomerLedgerService;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerLedgerServiceImpl implements CustomerLedgerService {

    private final CustomerLedgerRepository ledgerRepository;
    private final CustomerRepository customerRepository;
    private final EmployeeRepository employeeRepository;
    private final CashierSessionRepository sessionRepository;
    private final CustomerLedgerMapper ledgerMapper;

    @Override
    @Transactional
    public CustomerLedgerResponse recordManualTransaction(Long customerId, CreateLedgerEntryRequest request, Long employeeId) {
        if (request.getTransactionType() == LedgerTransactionType.SALE) {
            throw new BusinessValidationException(ErrorMessage.LEDGER_SALE_ENTRY_MANUAL);
        }

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.CUSTOMER_NOT_FOUND, customerId));

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.EMPLOYEE_NOT_FOUND, employeeId));

        CashierSession session = null;
        if (request.getSessionId() != null) {
            session = sessionRepository.findById(request.getSessionId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            ErrorMessage.SESSION_NOT_FOUND, request.getSessionId()));
        }

        BigDecimal newBalance = customer.getAccountBalance().add(request.getAmount());

        CustomerLedger entry = new CustomerLedger();
        entry.setCustomer(customer);
        entry.setSession(session);
        entry.setTransactionType(request.getTransactionType());
        entry.setReferenceType(request.getReferenceType());
        entry.setReferenceId(request.getReferenceId());
        entry.setAmount(request.getAmount());
        entry.setBalanceAfter(newBalance);
        entry.setNotes(request.getNotes());
        entry.setCreatedByEmployee(employee);

        CustomerLedger saved = ledgerRepository.save(entry);

        customer.setAccountBalance(newBalance);
        customerRepository.save(customer);

        log.info("Ledger entry recorded: id={}, customerId={}, type={}, amount={}, balanceAfter={}",
                saved.getId(), customerId, request.getTransactionType(), request.getAmount(), newBalance);

        return ledgerMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerLedgerResponse findById(Long customerId, Long ledgerId) {
        return ledgerRepository.findByIdAndCustomerId(ledgerId, customerId)
                .map(ledgerMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.LEDGER_ENTRY_NOT_FOUND, ledgerId));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<CustomerLedgerResponse> findByCustomerId(Long customerId, Pageable pageable) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException(ErrorMessage.CUSTOMER_NOT_FOUND, customerId);
        }
        return PagedResponse.of(
                ledgerRepository.findByCustomerIdOrderByCreatedAtDesc(customerId, pageable)
                        .map(ledgerMapper::toResponse));
    }
}
