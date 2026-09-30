package com.supermarket.cashier.service;

import com.supermarket.cashier.dto.request.CloseSessionRequest;
import com.supermarket.cashier.dto.request.OpenSessionRequest;
import com.supermarket.cashier.dto.response.CashierSessionResponse;
import com.supermarket.cashier.entity.CashierSession;
import com.supermarket.cashier.entity.SessionStatus;
import com.supermarket.cashier.mapper.CashierSessionMapper;
import com.supermarket.cashier.repository.CashierSessionRepository;
import com.supermarket.cashier.service.impl.CashierSessionServiceImpl;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.exception.UnauthorizedOperationException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.entity.Role;
import com.supermarket.employee.repository.EmployeeRepository;
import com.supermarket.sale.entity.PaymentMethod;
import com.supermarket.sale.entity.Sale;
import com.supermarket.sale.repository.SaleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CashierSessionServiceTest {

    @Mock private CashierSessionRepository sessionRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private SaleRepository saleRepository;
    @Mock private CashierSessionMapper sessionMapper;
    @InjectMocks private CashierSessionServiceImpl sessionService;

    private Employee employee;
    private CashierSession openSession;
    private CashierSessionResponse sessionResponse;

    @BeforeEach
    void setUp() {
        employee = new Employee();
        ReflectionTestUtils.setField(employee, "id", 1L);
        employee.setUsername("cashier1");
        employee.setFullName("Test Cashier");
        employee.setRole(Role.CASHIER);

        openSession = new CashierSession();
        ReflectionTestUtils.setField(openSession, "id", 10L);
        openSession.setEmployee(employee);
        openSession.setOpenedAt(LocalDateTime.now());
        openSession.setOpeningCash(new BigDecimal("200.00"));
        openSession.setStatus(SessionStatus.OPEN);

        sessionResponse = CashierSessionResponse.builder()
                .id(10L)
                .employeeId(1L)
                .employeeUsername("cashier1")
                .openingCash(new BigDecimal("200.00"))
                .status(SessionStatus.OPEN)
                .build();
    }

    // --- openSession ---

    @Test
    void openSession_success() {
        OpenSessionRequest request = new OpenSessionRequest();
        request.setOpeningCash(new BigDecimal("200.00"));

        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.existsByEmployeeIdAndStatus(1L, SessionStatus.OPEN)).thenReturn(false);
        when(sessionRepository.saveAndFlush(any())).thenReturn(openSession);
        when(sessionMapper.toResponse(openSession)).thenReturn(sessionResponse);

        CashierSessionResponse result = sessionService.openSession("cashier1", request);

        assertThat(result.getStatus()).isEqualTo(SessionStatus.OPEN);
        assertThat(result.getOpeningCash()).isEqualTo(new BigDecimal("200.00"));
        verify(sessionRepository).saveAndFlush(any(CashierSession.class));
    }

    @Test
    void openSession_concurrentOpenRejectedByUniqueIndex_throwsBusinessValidationException() {
        OpenSessionRequest request = new OpenSessionRequest();
        request.setOpeningCash(new BigDecimal("100.00"));

        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.existsByEmployeeIdAndStatus(1L, SessionStatus.OPEN)).thenReturn(false);
        when(sessionRepository.saveAndFlush(any()))
                .thenThrow(new DataIntegrityViolationException("uq_cashier_sessions_employee_open"));

        assertThatThrownBy(() -> sessionService.openSession("cashier1", request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("already have an open session");
    }

    @Test
    void openSession_employeeNotFound_throwsResourceNotFoundException() {
        when(employeeRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionService.openSession("ghost", new OpenSessionRequest()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void openSession_alreadyHasOpenSession_throwsBusinessValidationException() {
        OpenSessionRequest request = new OpenSessionRequest();
        request.setOpeningCash(new BigDecimal("100.00"));

        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.existsByEmployeeIdAndStatus(1L, SessionStatus.OPEN)).thenReturn(true);

        assertThatThrownBy(() -> sessionService.openSession("cashier1", request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("already have an open session");

        verify(sessionRepository, never()).save(any());
    }

    // --- closeSession ---

    @Test
    void closeSession_success_calculatesExpectedCash() {
        CloseSessionRequest request = new CloseSessionRequest();
        request.setClosingCash(new BigDecimal("350.00"));

        Sale cashSale = new Sale();
        cashSale.setPaymentMethod(PaymentMethod.CASH);
        cashSale.setTotal(new BigDecimal("150.00"));

        CashierSessionResponse closedResponse = CashierSessionResponse.builder()
                .id(10L).status(SessionStatus.CLOSED)
                .openingCash(new BigDecimal("200.00"))
                .closingCash(new BigDecimal("350.00"))
                .build();

        Sale cardSale = new Sale();
        cardSale.setPaymentMethod(PaymentMethod.CARD);
        cardSale.setTotal(new BigDecimal("500.00"));

        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(openSession));
        when(sessionRepository.save(openSession)).thenReturn(openSession);
        when(sessionMapper.toResponse(openSession)).thenReturn(closedResponse);
        when(saleRepository.findBySessionId(10L)).thenReturn(List.of(cashSale, cardSale));

        CashierSessionResponse result = sessionService.closeSession(10L, "cashier1", request);

        // 200 opening + 150 cash sale; card sales do not count towards the cash drawer
        assertThat(result.getExpectedClosingCash()).isEqualTo(new BigDecimal("350.00"));
        assertThat(openSession.getStatus()).isEqualTo(SessionStatus.CLOSED);
        assertThat(openSession.getClosingCash()).isEqualTo(new BigDecimal("350.00"));
        assertThat(openSession.getClosedAt()).isNotNull();
    }

    @Test
    void closeSession_otherCashiersSession_throwsUnauthorizedOperationException() {
        Employee otherCashier = new Employee();
        ReflectionTestUtils.setField(otherCashier, "id", 2L);
        otherCashier.setUsername("cashier2");
        otherCashier.setRole(Role.CASHIER);

        CloseSessionRequest request = new CloseSessionRequest();
        request.setClosingCash(new BigDecimal("1.00"));

        when(employeeRepository.findByUsername("cashier2")).thenReturn(Optional.of(otherCashier));
        when(sessionRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(openSession));

        assertThatThrownBy(() -> sessionService.closeSession(10L, "cashier2", request))
                .isInstanceOf(UnauthorizedOperationException.class)
                .hasMessageContaining("your own");

        assertThat(openSession.getStatus()).isEqualTo(SessionStatus.OPEN);
        verify(sessionRepository, never()).save(any());
    }

    @Test
    void closeSession_adminClosingAnotherEmployeesSession_succeeds() {
        Employee admin = new Employee();
        ReflectionTestUtils.setField(admin, "id", 99L);
        admin.setUsername("admin");
        admin.setRole(Role.ADMIN);

        CloseSessionRequest request = new CloseSessionRequest();
        request.setClosingCash(new BigDecimal("200.00"));

        when(employeeRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(sessionRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(openSession));
        when(sessionRepository.save(openSession)).thenReturn(openSession);
        when(sessionMapper.toResponse(openSession)).thenReturn(sessionResponse);
        when(saleRepository.findBySessionId(10L)).thenReturn(List.of());

        CashierSessionResponse result = sessionService.closeSession(10L, "admin", request);

        assertThat(result.getExpectedClosingCash()).isEqualTo(new BigDecimal("200.00"));
        assertThat(openSession.getStatus()).isEqualTo(SessionStatus.CLOSED);
    }

    @Test
    void closeSession_alreadyClosed_throwsBusinessValidationException() {
        openSession.setStatus(SessionStatus.CLOSED);
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(openSession));

        assertThatThrownBy(() -> sessionService.closeSession(10L, "cashier1", new CloseSessionRequest()))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("already closed");
    }

    @Test
    void closeSession_notFound_throwsResourceNotFoundException() {
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionService.closeSession(99L, "cashier1", new CloseSessionRequest()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void closeSession_employeeNotFound_throwsResourceNotFoundException() {
        when(employeeRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionService.closeSession(10L, "ghost", new CloseSessionRequest()))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(sessionRepository, never()).findByIdForUpdate(any());
    }

    // --- findById ---

    @Test
    void findById_success() {
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(openSession));
        when(sessionMapper.toResponse(openSession)).thenReturn(sessionResponse);

        CashierSessionResponse result = sessionService.findById(10L);

        assertThat(result.getId()).isEqualTo(10L);
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(sessionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // --- findActiveSession ---

    @Test
    void findActiveSession_success() {
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatus(1L, SessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(sessionMapper.toResponse(openSession)).thenReturn(sessionResponse);

        CashierSessionResponse result = sessionService.findActiveSession("cashier1");

        assertThat(result.getStatus()).isEqualTo(SessionStatus.OPEN);
    }

    @Test
    void findActiveSession_noOpenSession_throwsBusinessValidationException() {
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatus(1L, SessionStatus.OPEN))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionService.findActiveSession("cashier1"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("no open session");
    }

    // --- findAll ---

    @Test
    void findAll_success() {
        var pageable = PageRequest.of(0, 25);
        when(sessionRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(openSession), pageable, 1));
        when(sessionMapper.toResponse(openSession)).thenReturn(sessionResponse);

        PagedResponse<CashierSessionResponse> result = sessionService.findAll(pageable);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getMeta().getTotalElements()).isEqualTo(1);
    }

    // --- findByEmployee ---

    @Test
    void findByEmployee_success() {
        var pageable = PageRequest.of(0, 25);
        when(sessionRepository.findByEmployeeId(1L, pageable))
                .thenReturn(new PageImpl<>(List.of(openSession), pageable, 1));
        when(sessionMapper.toResponse(openSession)).thenReturn(sessionResponse);

        PagedResponse<CashierSessionResponse> result = sessionService.findByEmployee(1L, pageable);

        assertThat(result.getItems()).extracting(CashierSessionResponse::getEmployeeId).containsExactly(1L);
    }

    @Test
    void findActiveSession_employeeNotFound_throwsResourceNotFoundException() {
        when(employeeRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sessionService.findActiveSession("ghost"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
