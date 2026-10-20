package com.supermarket.sale.controller;

import com.supermarket.common.security.MethodSecurityTestConfig;
import org.springframework.context.annotation.Import;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.security.CustomUserDetailsService;
import com.supermarket.common.security.JwtService;
import com.supermarket.sale.dto.request.CreateSaleRequest;
import com.supermarket.sale.dto.request.SaleItemRequest;
import com.supermarket.sale.dto.response.SaleResponse;
import com.supermarket.sale.entity.PaymentMethod;
import com.supermarket.sale.service.SaleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(MethodSecurityTestConfig.class)
@WebMvcTest(value = SaleController.class, excludeAutoConfiguration = org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class)
class SaleControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockBean SaleService saleService;
    @MockBean JwtService jwtService;
    @MockBean CustomUserDetailsService userDetailsService;

    private SaleResponse saleResponse;
    private CreateSaleRequest validRequest;

    @BeforeEach
    void setUp() {
        saleResponse = SaleResponse.builder()
                .id(1L)
                .receiptNumber("REC-20240101-ABCD1234")
                .employeeId(1L).employeeUsername("cashier1")
                .sessionId(10L)
                .subtotal(new BigDecimal("999.99"))
                .discount(BigDecimal.ZERO)
                .tax(BigDecimal.ZERO)
                .total(new BigDecimal("999.99"))
                .paymentMethod(PaymentMethod.CASH)
                .items(List.of())
                .build();

        SaleItemRequest item = new SaleItemRequest();
        item.setProductId(1L);
        item.setQuantity(new BigDecimal("2"));

        validRequest = new CreateSaleRequest();
        validRequest.setItems(List.of(item));
        validRequest.setPaymentMethod(PaymentMethod.CASH);
    }

    // --- POST /api/sales ---

    @Test
    @WithMockUser(username = "cashier1", roles = "CASHIER")
    void createSale_withOpenSession_returns201() throws Exception {
        when(saleService.create(any(), eq("cashier1"))).thenReturn(saleResponse);

        mockMvc.perform(post("/api/sales")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.receiptNumber").value("REC-20240101-ABCD1234"))
                .andExpect(jsonPath("$.data.total").value(999.99));
    }

    @Test
    void createSale_unauthenticated_returns401() throws Exception {
        mockMvc.perform(post("/api/sales")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "cashier1")
    void createSale_noOpenSession_returns400() throws Exception {
        when(saleService.create(any(), any()))
                .thenThrow(new BusinessValidationException(ErrorMessage.NO_OPEN_SESSION));

        mockMvc.perform(post("/api/sales")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @WithMockUser
    void createSale_emptyItemList_returns400() throws Exception {
        validRequest.setItems(List.of());

        mockMvc.perform(post("/api/sales")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.items").exists());
    }

    @Test
    @WithMockUser
    void createSale_insufficientStock_returns400() throws Exception {
        when(saleService.create(any(), any()))
                .thenThrow(new BusinessValidationException(ErrorMessage.SALE_INSUFFICIENT_STOCK, "Laptop", 1, 5));

        mockMvc.perform(post("/api/sales")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Not enough stock of Laptop: 1 available, 5 requested. Lower the quantity, or receive more stock first"));
    }

    // --- GET /api/sales/{id} ---

    @Test
    @WithMockUser
    void getSaleById_found_returns200() throws Exception {
        when(saleService.findById(1L)).thenReturn(saleResponse);

        mockMvc.perform(get("/api/sales/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.receiptNumber").value("REC-20240101-ABCD1234"));
    }

    @Test
    @WithMockUser
    void getSaleById_notFound_returns404() throws Exception {
        when(saleService.findById(99L))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.SALE_NOT_FOUND, 99L));

        mockMvc.perform(get("/api/sales/99"))
                .andExpect(status().isNotFound());
    }

    // --- GET /api/sales/receipt/{receiptNumber} ---

    @Test
    @WithMockUser
    void getSaleByReceiptNumber_found_returns200() throws Exception {
        when(saleService.findByReceiptNumber("REC-20240101-ABCD1234")).thenReturn(saleResponse);

        mockMvc.perform(get("/api/sales/receipt/REC-20240101-ABCD1234"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.paymentMethod").value("CASH"));
    }

    // --- GET /api/sales ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllSales_asAdmin_returns200WithPagedStructure() throws Exception {
        PagedResponse<SaleResponse> paged = PagedResponse.<SaleResponse>builder()
                .items(List.of(saleResponse))
                .meta(PagedResponse.Meta.builder().page(0).size(25).totalElements(1).totalPages(1).build())
                .build();
        when(saleService.findAll(any())).thenReturn(paged);

        mockMvc.perform(get("/api/sales"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].receiptNumber").value("REC-20240101-ABCD1234"))
                .andExpect(jsonPath("$.data.meta.totalElements").value(1));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void getAllSales_asCashier_returns403() throws Exception {
        mockMvc.perform(get("/api/sales"))
                .andExpect(status().isForbidden());
    }

    // --- GET /api/sales/session/{sessionId} ---

    @Test
    @WithMockUser
    void getSalesBySession_returns200() throws Exception {
        when(saleService.findBySession(10L)).thenReturn(List.of(saleResponse));

        mockMvc.perform(get("/api/sales/session/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].sessionId").value(10));
    }
}
