package com.supermarket.customer.service;

import com.supermarket.cashier.entity.CashierSession;
import com.supermarket.cashier.repository.CashierSessionRepository;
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
import com.supermarket.customer.service.impl.CustomerLedgerServiceImpl;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerLedgerServiceTest {

    @Mock private CustomerLedgerRepository ledgerRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private CashierSessionRepository sessionRepository;
    @Mock private CustomerLedgerMapper ledgerMapper;
    @InjectMocks private CustomerLedgerServiceImpl ledgerService;

    private Customer customer;
    private Employee employee;
    private CustomerLedger ledgerEntry;
    private CustomerLedgerResponse ledgerResponse;

    @BeforeEach
    void setUp() {
        customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", 1L);
        customer.setAccountBalance(BigDecimal.ZERO);

        employee = new Employee();
        ReflectionTestUtils.setField(employee, "id", 10L);

        ledgerEntry = new CustomerLedger();
        ReflectionTestUtils.setField(ledgerEntry, "id", 100L);
        ledgerEntry.setCustomer(customer);
        ledgerEntry.setTransactionType(LedgerTransactionType.PAYMENT);
        ledgerEntry.setAmount(new BigDecimal("50.00"));
        ledgerEntry.setBalanceAfter(new BigDecimal("50.00"));
        ledgerEntry.setCreatedByEmployee(employee);

        ledgerResponse = CustomerLedgerResponse.builder()
                .id(100L)
                .customerId(1L)
                .transactionType(LedgerTransactionType.PAYMENT)
                .amount(new BigDecimal("50.00"))
                .balanceAfter(new BigDecimal("50.00"))
                .createdByEmployeeId(10L)
                .build();
    }

    // --- recordManualTransaction ---

    @Test
    void recordManualTransaction_payment_success() {
        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setTransactionType(LedgerTransactionType.PAYMENT);
        request.setAmount(new BigDecimal("50.00"));

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employee));
        when(ledgerRepository.save(any())).thenReturn(ledgerEntry);
        when(customerRepository.save(any())).thenReturn(customer);
        when(ledgerMapper.toResponse(ledgerEntry)).thenReturn(ledgerResponse);

        CustomerLedgerResponse result = ledgerService.recordManualTransaction(1L, request, 10L);

        assertThat(result.getAmount()).isEqualByComparingTo("50.00");
        assertThat(result.getBalanceAfter()).isEqualByComparingTo("50.00");
        verify(ledgerRepository).save(any(CustomerLedger.class));
        verify(customerRepository).save(customer);
    }

    @Test
    void recordManualTransaction_debitAdjustment_updatesBalanceCorrectly() {
        customer.setAccountBalance(new BigDecimal("100.00"));

        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setTransactionType(LedgerTransactionType.ADJUSTMENT);
        request.setAmount(new BigDecimal("-30.00"));

        CustomerLedgerResponse debitResponse = CustomerLedgerResponse.builder()
                .id(101L).customerId(1L)
                .transactionType(LedgerTransactionType.ADJUSTMENT)
                .amount(new BigDecimal("-30.00"))
                .balanceAfter(new BigDecimal("70.00"))
                .build();

        CustomerLedger debitEntry = new CustomerLedger();
        ReflectionTestUtils.setField(debitEntry, "id", 101L);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employee));
        when(ledgerRepository.save(any())).thenReturn(debitEntry);
        when(customerRepository.save(any())).thenReturn(customer);
        when(ledgerMapper.toResponse(debitEntry)).thenReturn(debitResponse);

        CustomerLedgerResponse result = ledgerService.recordManualTransaction(1L, request, 10L);

        assertThat(result.getBalanceAfter()).isEqualByComparingTo("70.00");
        assertThat(customer.getAccountBalance()).isEqualByComparingTo("70.00");
    }

    @Test
    void recordManualTransaction_withSession_loadsSession() {
        CashierSession session = new CashierSession();
        ReflectionTestUtils.setField(session, "id", 5L);

        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setTransactionType(LedgerTransactionType.PAYMENT);
        request.setAmount(new BigDecimal("20.00"));
        request.setSessionId(5L);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employee));
        when(sessionRepository.findById(5L)).thenReturn(Optional.of(session));
        when(ledgerRepository.save(any())).thenReturn(ledgerEntry);
        when(customerRepository.save(any())).thenReturn(customer);
        when(ledgerMapper.toResponse(ledgerEntry)).thenReturn(ledgerResponse);

        ledgerService.recordManualTransaction(1L, request, 10L);

        verify(sessionRepository).findById(5L);
    }

    @Test
    void recordManualTransaction_saleType_throwsBusinessValidationException() {
        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setTransactionType(LedgerTransactionType.SALE);
        request.setAmount(new BigDecimal("-100.00"));

        assertThatThrownBy(() -> ledgerService.recordManualTransaction(1L, request, 10L))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Sale entries");

        verify(ledgerRepository, never()).save(any());
        verify(customerRepository, never()).findById(any());
    }

    @Test
    void recordManualTransaction_customerNotFound_throwsResourceNotFoundException() {
        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setTransactionType(LedgerTransactionType.PAYMENT);
        request.setAmount(new BigDecimal("50.00"));

        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ledgerService.recordManualTransaction(99L, request, 10L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(ledgerRepository, never()).save(any());
    }

    @Test
    void recordManualTransaction_sessionNotFound_throwsResourceNotFoundException() {
        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setTransactionType(LedgerTransactionType.PAYMENT);
        request.setAmount(new BigDecimal("50.00"));
        request.setSessionId(999L);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employee));
        when(sessionRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ledgerService.recordManualTransaction(1L, request, 10L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");

        verify(ledgerRepository, never()).save(any());
    }

    // --- findById ---

    @Test
    void findById_success() {
        when(ledgerRepository.findByIdAndCustomerId(100L, 1L)).thenReturn(Optional.of(ledgerEntry));
        when(ledgerMapper.toResponse(ledgerEntry)).thenReturn(ledgerResponse);

        CustomerLedgerResponse result = ledgerService.findById(1L, 100L);

        assertThat(result.getId()).isEqualTo(100L);
        assertThat(result.getCustomerId()).isEqualTo(1L);
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(ledgerRepository.findByIdAndCustomerId(999L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ledgerService.findById(1L, 999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    // --- findByCustomerId ---

    @Test
    void findByCustomerId_success() {
        Pageable pageable = PageRequest.of(0, 25);
        Page<CustomerLedger> page = new PageImpl<>(List.of(ledgerEntry));

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(ledgerRepository.findByCustomerIdOrderByCreatedAtDesc(1L, pageable)).thenReturn(page);
        when(ledgerMapper.toResponse(ledgerEntry)).thenReturn(ledgerResponse);

        PagedResponse<CustomerLedgerResponse> result = ledgerService.findByCustomerId(1L, pageable);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getId()).isEqualTo(100L);
    }

    @Test
    void findByCustomerId_customerNotFound_throwsResourceNotFoundException() {
        when(customerRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> ledgerService.findByCustomerId(99L, PageRequest.of(0, 25)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }
}
