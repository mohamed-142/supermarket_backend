package com.supermarket.report.service;

import com.supermarket.report.dto.*;

import java.time.LocalDate;
import java.util.List;

public interface ReportService {

    SalesReportResponse getSalesReport(LocalDate from, LocalDate to);

    CashierSalesReportResponse getCashierSalesReport(Long employeeId, LocalDate from, LocalDate to);

    List<ProductSalesReportResponse> getProductSalesReport(LocalDate from, LocalDate to);

    LowStockReportResponse getLowStockReport();

    List<SessionSummaryReportResponse> getSessionSummaries();

    SessionSummaryReportResponse getSessionSummary(Long sessionId);
}
