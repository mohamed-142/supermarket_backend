package com.supermarket.customer.controller;

import com.supermarket.common.security.MethodSecurityTestConfig;
import org.springframework.context.annotation.Import;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.security.CustomUserDetailsService;
import com.supermarket.common.security.JwtService;
import com.supermarket.common.security.WithMockEmployee;
import com.supermarket.customer.dto.request.CreateLedgerEntryRequest;
import com.supermarket.customer.dto.response.CustomerLedgerResponse;
import com.supermarket.customer.entity.LedgerTransactionType;
import com.supermarket.customer.service.CustomerLedgerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(MethodSecurityTestConfig.class)
@WebMvcTest(value = CustomerLedgerController.class, excludeAutoConfiguration = org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class)
class CustomerLedgerControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockBean CustomerLedgerService ledgerService;
    @MockBean JwtService jwtService;
    @MockBean CustomUserDetailsService userDetailsService;

    private CustomerLedgerResponse ledgerResponse;

    @BeforeEach
    void setUp() {
        ledgerResponse = CustomerLedgerResponse.builder()
                .id(1L)
                .customerId(10L)
                .transactionType(LedgerTransactionType.PAYMENT)
                .amount(new BigDecimal("50.00"))
                .balanceAfter(new BigDecimal("50.00"))
                .createdByEmployeeId(5L)
                .createdByEmployeeName("John Doe")
                .build();
    }

    // --- POST /api/customers/{customerId}/ledger ---

    @Test
    @WithMockEmployee(id = 5L, role = "ADMIN")
    void recordTransaction_asAdmin_returns201() throws Exception {
        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setTransactionType(LedgerTransactionType.PAYMENT);
        request.setAmount(new BigDecimal("50.00"));

        when(ledgerService.recordManualTransaction(eq(10L), any(), any())).thenReturn(ledgerResponse);

        mockMvc.perform(post("/api/customers/10/ledger")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.transactionType").value("PAYMENT"))
                .andExpect(jsonPath("$.data.amount").value(50.00));
    }

    @Test
    @WithMockEmployee(id = 5L, role = "CASHIER")
    void recordTransaction_asCashier_returns201() throws Exception {
        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setTransactionType(LedgerTransactionType.PAYMENT);
        request.setAmount(new BigDecimal("50.00"));

        when(ledgerService.recordManualTransaction(eq(10L), any(), any())).thenReturn(ledgerResponse);

        mockMvc.perform(post("/api/customers/10/ledger")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void recordTransaction_unauthenticated_returns401() throws Exception {
        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setTransactionType(LedgerTransactionType.PAYMENT);
        request.setAmount(new BigDecimal("50.00"));

        mockMvc.perform(post("/api/customers/10/ledger")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockEmployee(id = 5L, role = "ADMIN")
    void recordTransaction_nullAmount_returns400() throws Exception {
        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setTransactionType(LedgerTransactionType.PAYMENT);

        mockMvc.perform(post("/api/customers/10/ledger")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @WithMockEmployee(id = 5L, role = "ADMIN")
    void recordTransaction_nullTransactionType_returns400() throws Exception {
        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setAmount(new BigDecimal("50.00"));

        mockMvc.perform(post("/api/customers/10/ledger")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @WithMockEmployee(id = 5L, role = "ADMIN")
    void recordTransaction_saleType_returns400() throws Exception {
        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setTransactionType(LedgerTransactionType.SALE);
        request.setAmount(new BigDecimal("-100.00"));

        when(ledgerService.recordManualTransaction(eq(10L), any(), any()))
                .thenThrow(new BusinessValidationException(ErrorMessage.LEDGER_SALE_ENTRY_MANUAL));

        mockMvc.perform(post("/api/customers/10/ledger")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Sale entries are recorded automatically when a sale is made. Choose another entry type, such as a payment"));
    }

    @Test
    @WithMockEmployee(id = 5L, role = "ADMIN")
    void recordTransaction_customerNotFound_returns404() throws Exception {
        CreateLedgerEntryRequest request = new CreateLedgerEntryRequest();
        request.setTransactionType(LedgerTransactionType.PAYMENT);
        request.setAmount(new BigDecimal("50.00"));

        when(ledgerService.recordManualTransaction(eq(99L), any(), any()))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.CUSTOMER_NOT_FOUND, 99L));

        mockMvc.perform(post("/api/customers/99/ledger")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    // --- GET /api/customers/{customerId}/ledger ---

    @Test
    @WithMockUser
    void findByCustomer_returns200() throws Exception {
        PagedResponse<CustomerLedgerResponse> paged = PagedResponse.<CustomerLedgerResponse>builder()
                .items(List.of(ledgerResponse))
                .meta(PagedResponse.Meta.builder().page(0).size(25).totalElements(1).totalPages(1).build())
                .build();

        when(ledgerService.findByCustomerId(eq(10L), any(Pageable.class))).thenReturn(paged);

        mockMvc.perform(get("/api/customers/10/ledger"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items[0].transactionType").value("PAYMENT"))
                .andExpect(jsonPath("$.data.meta.totalElements").value(1));
    }

    @Test
    @WithMockUser
    void findByCustomer_customerNotFound_returns404() throws Exception {
        when(ledgerService.findByCustomerId(eq(99L), any(Pageable.class)))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.CUSTOMER_NOT_FOUND, 99L));

        mockMvc.perform(get("/api/customers/99/ledger"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    // --- GET /api/customers/{customerId}/ledger/{id} ---

    @Test
    @WithMockUser
    void findById_success_returns200() throws Exception {
        when(ledgerService.findById(10L, 1L)).thenReturn(ledgerResponse);

        mockMvc.perform(get("/api/customers/10/ledger/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.transactionType").value("PAYMENT"));
    }

    @Test
    @WithMockUser
    void findById_notFound_returns404() throws Exception {
        when(ledgerService.findById(eq(10L), eq(999L)))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.LEDGER_ENTRY_NOT_FOUND, 999L));

        mockMvc.perform(get("/api/customers/10/ledger/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }
}
