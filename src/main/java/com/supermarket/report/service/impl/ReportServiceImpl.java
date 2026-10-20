package com.supermarket.report.service.impl;

import com.supermarket.cashier.entity.CashierSession;
import com.supermarket.cashier.entity.SessionStatus;
import com.supermarket.cashier.repository.CashierSessionRepository;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.delivery.entity.Delivery;
import com.supermarket.delivery.repository.DeliveryRepository;
import com.supermarket.delivery.repository.PurchaseTotals;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.repository.EmployeeRepository;
import com.supermarket.product.entity.Product;
import com.supermarket.product.repository.ProductRepository;
import com.supermarket.report.dto.*;
import com.supermarket.report.service.ReportService;
import com.supermarket.sale.entity.PaymentMethod;
import com.supermarket.sale.entity.Sale;
import com.supermarket.sale.entity.SaleItem;
import com.supermarket.sale.repository.SaleItemRepository;
import com.supermarket.sale.repository.SaleRepository;
import com.supermarket.supplier.entity.Supplier;
import com.supermarket.supplier.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private static final int MONEY_SCALE = 2;

    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final CashierSessionRepository sessionRepository;
    private final EmployeeRepository employeeRepository;
    private final ProductRepository productRepository;
    private final DeliveryRepository deliveryRepository;
    private final SupplierRepository supplierRepository;

    @Override
    @Transactional(readOnly = true)
    public SalesReportResponse getSalesReport(LocalDate from, LocalDate to) {
        log.info("Generating sales report: from={}, to={}", from, to);
        List<Sale> sales = saleRepository.findByCreatedAtBetween(startOf(from), endOf(to));

        BigDecimal totalRevenue = sum(sales, Sale::getTotal);
        BigDecimal totalDiscount = sum(sales, Sale::getDiscount);
        BigDecimal totalTax = sum(sales, Sale::getTax);

        Map<PaymentMethod, Long> salesByMethod = sales.stream()
                .collect(Collectors.groupingBy(Sale::getPaymentMethod, Collectors.counting()));

        Map<PaymentMethod, BigDecimal> revenueByMethod = sales.stream()
                .collect(Collectors.groupingBy(Sale::getPaymentMethod,
                        Collectors.reducing(BigDecimal.ZERO, Sale::getTotal, BigDecimal::add)));

        SalesReportResponse report = SalesReportResponse.builder()
                .from(from)
                .to(to)
                .totalSales(sales.size())
                .totalRevenue(totalRevenue)
                .totalDiscount(totalDiscount)
                .totalTax(totalTax)
                .salesByPaymentMethod(salesByMethod)
                .revenueByPaymentMethod(revenueByMethod)
                .build();
        log.info("Sales report done: from={}, to={}, totalSales={}, totalRevenue={}", from, to, sales.size(), totalRevenue);
        return report;
    }

    @Override
    @Transactional(readOnly = true)
    public PurchasesReportResponse getPurchasesReport(LocalDate from, LocalDate to) {
        List<SupplierPurchasesResponse> suppliers = deliveryRepository
                .sumBySupplier(from.atStartOfDay(), to.plusDays(1).atStartOfDay()).stream()
                .map(row -> SupplierPurchasesResponse.builder()
                        .supplierId(row.getSupplierId())
                        .supplierNameAr(row.getNameAr())
                        .supplierNameEn(row.getNameEn())
                        .supplierIsPlaceholder(row.getIsPlaceholder())
                        .deliveryCount(row.getDeliveryCount())
                        .totalCost(row.getTotalCost())
                        .build())
                .toList();
        return PurchasesReportResponse.builder()
                .from(from)
                .to(to)
                .deliveryCount(suppliers.stream().mapToLong(SupplierPurchasesResponse::getDeliveryCount).sum())
                .totalCost(sum(suppliers, SupplierPurchasesResponse::getTotalCost))
                .suppliers(suppliers)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierPurchasesReportResponse getSupplierPurchasesReport(Long supplierId, LocalDate from, LocalDate to) {
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.SUPPLIER_NOT_FOUND, supplierId));
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();
        List<Delivery> deliveries = deliveryRepository.findReceived(supplierId, start, end);
        List<ProductPurchasesResponse> products = deliveryRepository.sumByProduct(supplierId, start, end).stream()
                .map(ReportServiceImpl::productPurchases)
                .toList();
        return SupplierPurchasesReportResponse.builder()
                .supplierId(supplier.getId())
                .supplierNameAr(supplier.getNameAr())
                .supplierNameEn(supplier.getNameEn())
                .from(from)
                .to(to)
                .deliveryCount(deliveries.size())
                .totalCost(sum(deliveries, Delivery::getTotalCost))
                .products(products)
                .build();
    }

    private static ProductPurchasesResponse productPurchases(PurchaseTotals.ByProduct row) {
        return ProductPurchasesResponse.builder()
                .productId(row.getProductId())
                .sku(row.getSku())
                .nameAr(row.getNameAr())
                .nameEn(row.getNameEn())
                .unitOfMeasure(row.getUnitOfMeasure())
                .quantity(row.getQuantity())
                .totalCost(row.getTotalCost())
                .averageUnitCost(row.getTotalCost().divide(row.getQuantity(), MONEY_SCALE, RoundingMode.HALF_UP))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public CashierSalesReportResponse getCashierSalesReport(Long employeeId, LocalDate from, LocalDate to) {
        log.info("Generating cashier sales report: employeeId={}, from={}, to={}", employeeId, from, to);
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.EMPLOYEE_NOT_FOUND, employeeId));

        List<Sale> sales = saleRepository.findByEmployeeIdAndCreatedAtBetween(
                employeeId, startOf(from), endOf(to));

        log.info("Cashier sales report done: employee='{}', totalSales={}", employee.getUsername(), sales.size());
        return CashierSalesReportResponse.builder()
                .employeeId(employee.getId())
                .username(employee.getUsername())
                .fullName(employee.getFullName())
                .from(from)
                .to(to)
                .totalSales(sales.size())
                .totalRevenue(sum(sales, Sale::getTotal))
                .totalDiscount(sum(sales, Sale::getDiscount))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductSalesReportResponse> getProductSalesReport(LocalDate from, LocalDate to) {
        log.info("Generating product sales report: from={}, to={}", from, to);
        List<SaleItem> items = saleItemRepository.findBySale_CreatedAtBetween(startOf(from), endOf(to));

        List<ProductSalesReportResponse> result = items.stream()
                .collect(Collectors.groupingBy(item -> item.getProduct().getId()))
                .entrySet().stream()
                .map(entry -> {
                    List<SaleItem> productItems = entry.getValue();
                    Product product = productItems.get(0).getProduct();
                    BigDecimal totalQty = productItems.stream()
                            .map(SaleItem::getQuantity)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal totalRevenue = productItems.stream()
                            .map(SaleItem::getTotalPrice)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return ProductSalesReportResponse.builder()
                            .productId(product.getId())
                            .sku(product.getSku())
                            .nameAr(product.getNameAr())
                            .nameEn(product.getNameEn())
                            .totalQuantitySold(totalQty)
                            .totalRevenue(totalRevenue)
                            .build();
                })
                .sorted(Comparator.comparing(ProductSalesReportResponse::getTotalRevenue).reversed())
                .toList();
        log.info("Product sales report done: from={}, to={}, distinctProducts={}", from, to, result.size());
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public LowStockReportResponse getLowStockReport() {
        log.info("Generating low stock report");
        List<Product> lowStock = productRepository.findLowStockProducts();

        List<LowStockItemResponse> items = lowStock.stream()
                .map(p -> LowStockItemResponse.builder()
                        .productId(p.getId())
                        .sku(p.getSku())
                        .nameAr(p.getNameAr())
                        .nameEn(p.getNameEn())
                        .currentStock(p.getStockQuantity())
                        .minimumStockLevel(p.getMinimumStockLevel())
                        .deficit(p.getMinimumStockLevel().subtract(p.getStockQuantity()))
                        .build())
                .toList();

        if (!items.isEmpty()) {
            log.warn("Low stock report: {} product(s) below minimum stock level", items.size());
        } else {
            log.info("Low stock report: all products are adequately stocked");
        }

        return LowStockReportResponse.builder()
                .generatedAt(LocalDateTime.now())
                .totalItems(items.size())
                .items(items)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SessionSummaryReportResponse> getSessionSummaries() {
        log.info("Generating all session summaries");
        List<SessionSummaryReportResponse> summaries = sessionRepository.findAll().stream()
                .map(this::buildSessionSummary)
                .toList();
        log.info("Session summaries done: totalSessions={}", summaries.size());
        return summaries;
    }

    @Override
    @Transactional(readOnly = true)
    public SessionSummaryReportResponse getSessionSummary(Long sessionId) {
        log.info("Generating session summary: sessionId={}", sessionId);
        CashierSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.SESSION_NOT_FOUND, sessionId));
        return buildSessionSummary(session);
    }

    private SessionSummaryReportResponse buildSessionSummary(CashierSession session) {
        List<Sale> sales = saleRepository.findBySessionId(session.getId());

        BigDecimal totalRevenue = sum(sales, Sale::getTotal);

        List<Sale> cashSales = sales.stream()
                .filter(s -> s.getPaymentMethod() == PaymentMethod.CASH)
                .toList();
        BigDecimal cashRevenue = sum(cashSales, Sale::getTotal);

        boolean isClosed = session.getStatus() == SessionStatus.CLOSED;
        BigDecimal expectedClosingCash = isClosed ? session.getOpeningCash().add(cashRevenue) : null;

        if (isClosed && session.getClosingCash() != null && expectedClosingCash != null) {
            int cmp = session.getClosingCash().compareTo(expectedClosingCash);
            if (cmp != 0) {
                log.warn("Cash discrepancy for session id={}, employee='{}': expected={}, actual={}, diff={}",
                        session.getId(), session.getEmployee().getUsername(),
                        expectedClosingCash, session.getClosingCash(),
                        session.getClosingCash().subtract(expectedClosingCash));
            }
        }

        return SessionSummaryReportResponse.builder()
                .sessionId(session.getId())
                .employeeId(session.getEmployee().getId())
                .username(session.getEmployee().getUsername())
                .fullName(session.getEmployee().getFullName())
                .status(session.getStatus())
                .openedAt(session.getOpenedAt())
                .closedAt(session.getClosedAt())
                .openingCash(session.getOpeningCash())
                .closingCash(session.getClosingCash())
                .expectedClosingCash(expectedClosingCash)
                .totalSales(sales.size())
                .totalRevenue(totalRevenue)
                .cashSalesCount(cashSales.size())
                .cashRevenue(cashRevenue)
                .build();
    }

    private <T> BigDecimal sum(List<T> list, java.util.function.Function<T, BigDecimal> mapper) {
        return list.stream().map(mapper).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private LocalDateTime startOf(LocalDate date) {
        return date.atStartOfDay();
    }

    private LocalDateTime endOf(LocalDate date) {
        return date.atTime(LocalTime.MAX);
    }
}
