package com.supermarket.report.controller;

import com.supermarket.common.response.ApiResponse;
import com.supermarket.report.dto.*;
import com.supermarket.report.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Reports", description = "Business intelligence reports — read-only")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ReportController {

    private final ReportService reportService;

    @Operation(summary = "Sales report for a date range")
    @GetMapping("/sales")
    public ResponseEntity<ApiResponse<SalesReportResponse>> getSalesReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getSalesReport(from, to)));
    }

    @Operation(summary = "Sales report for a specific cashier")
    @GetMapping("/sales/cashier/{employeeId}")
    public ResponseEntity<ApiResponse<CashierSalesReportResponse>> getCashierSalesReport(
            @PathVariable Long employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(
                reportService.getCashierSalesReport(employeeId, from, to)));
    }

    @Operation(summary = "Product sales report for a date range — sorted by revenue")
    @GetMapping("/sales/products")
    public ResponseEntity<ApiResponse<List<ProductSalesReportResponse>>> getProductSalesReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getProductSalesReport(from, to)));
    }

    @Operation(summary = "Products currently at or below minimum stock level")
    @GetMapping("/low-stock")
    public ResponseEntity<ApiResponse<LowStockReportResponse>> getLowStockReport() {
        return ResponseEntity.ok(ApiResponse.success(reportService.getLowStockReport()));
    }

    @Operation(summary = "Summary of all closed cashier sessions")
    @GetMapping("/sessions")
    public ResponseEntity<ApiResponse<List<SessionSummaryReportResponse>>> getSessionSummaries() {
        return ResponseEntity.ok(ApiResponse.success(reportService.getSessionSummaries()));
    }

    @Operation(summary = "Summary for a specific cashier session")
    @GetMapping("/sessions/{sessionId}")
    public ResponseEntity<ApiResponse<SessionSummaryReportResponse>> getSessionSummary(
            @PathVariable Long sessionId) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getSessionSummary(sessionId)));
    }

    @Operation(summary = "Purchases: spending per supplier, biggest first (cancelled deliveries left out)")
    @GetMapping("/purchases")
    public ResponseEntity<ApiResponse<PurchasesReportResponse>> getPurchasesReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getPurchasesReport(from, to)));
    }

    @Operation(summary = "Purchases from one supplier, per product")
    @GetMapping("/purchases/suppliers/{supplierId}")
    public ResponseEntity<ApiResponse<SupplierPurchasesReportResponse>> getSupplierPurchasesReport(
            @PathVariable Long supplierId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getSupplierPurchasesReport(supplierId, from, to)));
    }
}
