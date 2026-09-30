package com.supermarket.report.controller;

import com.supermarket.common.security.MethodSecurityTestConfig;
import org.springframework.context.annotation.Import;
import com.supermarket.cashier.entity.SessionStatus;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.security.CustomUserDetailsService;
import com.supermarket.common.security.JwtService;
import com.supermarket.report.dto.*;
import com.supermarket.report.service.ReportService;
import com.supermarket.sale.entity.PaymentMethod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(MethodSecurityTestConfig.class)
@WebMvcTest(value = ReportController.class, excludeAutoConfiguration = org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class)
class ReportControllerTest {

    @Autowired MockMvc mockMvc;

    @MockBean ReportService reportService;
    @MockBean JwtService jwtService;
    @MockBean CustomUserDetailsService userDetailsService;

    private SalesReportResponse salesReport;
    private LowStockReportResponse lowStockReport;
    private SessionSummaryReportResponse sessionSummary;

    @BeforeEach
    void setUp() {
        salesReport = SalesReportResponse.builder()
                .totalSales(10)
                .totalRevenue(new BigDecimal("5000.00"))
                .totalDiscount(new BigDecimal("100.00"))
                .totalTax(BigDecimal.ZERO)
                .salesByPaymentMethod(Map.of(PaymentMethod.CASH, 6L, PaymentMethod.CARD, 4L))
                .revenueByPaymentMethod(Map.of(
                        PaymentMethod.CASH, new BigDecimal("2500.00"),
                        PaymentMethod.CARD, new BigDecimal("2500.00")))
                .build();

        lowStockReport = LowStockReportResponse.builder()
                .generatedAt(LocalDateTime.now())
                .totalItems(2)
                .items(List.of(
                        LowStockItemResponse.builder()
                                .productId(1L).sku("SKU-001").nameAr("Laptop")
                                .currentStock(new BigDecimal("1")).minimumStockLevel(new BigDecimal("5")).deficit(new BigDecimal("4"))
                                .build()))
                .build();

        sessionSummary = SessionSummaryReportResponse.builder()
                .sessionId(1L).employeeId(1L).username("cashier1")
                .status(SessionStatus.CLOSED)
                .openingCash(new BigDecimal("200.00"))
                .closingCash(new BigDecimal("450.00"))
                .expectedClosingCash(new BigDecimal("450.00"))
                .totalSales(10).totalRevenue(new BigDecimal("1500.00"))
                .cashSalesCount(6).cashRevenue(new BigDecimal("900.00"))
                .build();
    }

    // --- Access control ---

    @Test
    void allReportEndpoints_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/reports/sales?from=2024-01-01&to=2024-01-31"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void allReportEndpoints_asCashier_returns403() throws Exception {
        mockMvc.perform(get("/api/reports/sales?from=2024-01-01&to=2024-01-31"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/reports/low-stock"))
                .andExpect(status().isForbidden());
    }

    // --- GET /api/reports/sales ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void getSalesReport_asAdmin_returns200() throws Exception {
        when(reportService.getSalesReport(any(), any())).thenReturn(salesReport);

        mockMvc.perform(get("/api/reports/sales?from=2024-01-01&to=2024-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalSales").value(10))
                .andExpect(jsonPath("$.data.totalRevenue").value(5000.00));
    }

    // --- GET /api/reports/sales/cashier/{id} ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void getCashierSalesReport_asAdmin_returns200() throws Exception {
        CashierSalesReportResponse cashierReport = CashierSalesReportResponse.builder()
                .employeeId(1L).username("cashier1").fullName("John Doe")
                .totalSales(5).totalRevenue(new BigDecimal("2500.00"))
                .totalDiscount(new BigDecimal("50.00"))
                .build();

        when(reportService.getCashierSalesReport(eq(1L), any(), any())).thenReturn(cashierReport);

        mockMvc.perform(get("/api/reports/sales/cashier/1?from=2024-01-01&to=2024-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("cashier1"))
                .andExpect(jsonPath("$.data.totalSales").value(5));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getCashierSalesReport_employeeNotFound_returns404() throws Exception {
        when(reportService.getCashierSalesReport(eq(99L), any(), any()))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.EMPLOYEE_NOT_FOUND, 99L));

        mockMvc.perform(get("/api/reports/sales/cashier/99?from=2024-01-01&to=2024-01-31"))
                .andExpect(status().isNotFound());
    }

    // --- GET /api/reports/sales/products ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void getProductSalesReport_returns200() throws Exception {
        ProductSalesReportResponse productReport = ProductSalesReportResponse.builder()
                .productId(1L).sku("SKU-001").nameAr("Laptop")
                .totalQuantitySold(new BigDecimal("10")).totalRevenue(new BigDecimal("9999.90"))
                .build();

        when(reportService.getProductSalesReport(any(), any())).thenReturn(List.of(productReport));

        mockMvc.perform(get("/api/reports/sales/products?from=2024-01-01&to=2024-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].sku").value("SKU-001"))
                .andExpect(jsonPath("$.data[0].totalQuantitySold").value(10));
    }

    // --- GET /api/reports/low-stock ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void getLowStockReport_returns200() throws Exception {
        when(reportService.getLowStockReport()).thenReturn(lowStockReport);

        mockMvc.perform(get("/api/reports/low-stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(2))
                .andExpect(jsonPath("$.data.items[0].deficit").value(4));
    }

    // --- GET /api/reports/sessions ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void getSessionSummaries_returns200() throws Exception {
        when(reportService.getSessionSummaries()).thenReturn(List.of(sessionSummary));

        mockMvc.perform(get("/api/reports/sessions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].sessionId").value(1))
                .andExpect(jsonPath("$.data[0].expectedClosingCash").value(450.00))
                .andExpect(jsonPath("$.data[0].cashSalesCount").value(6));
    }

    // --- GET /api/reports/sessions/{id} ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void getSessionSummary_returns200() throws Exception {
        when(reportService.getSessionSummary(1L)).thenReturn(sessionSummary);

        mockMvc.perform(get("/api/reports/sessions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRevenue").value(1500.00));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getSessionSummary_notFound_returns404() throws Exception {
        when(reportService.getSessionSummary(99L))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.SESSION_NOT_FOUND, 99L));

        mockMvc.perform(get("/api/reports/sessions/99"))
                .andExpect(status().isNotFound());
    }
}
