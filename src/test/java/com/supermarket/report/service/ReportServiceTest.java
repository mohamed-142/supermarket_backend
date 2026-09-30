package com.supermarket.report.service;

import com.supermarket.cashier.entity.CashierSession;
import com.supermarket.cashier.entity.SessionStatus;
import com.supermarket.cashier.repository.CashierSessionRepository;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.entity.Role;
import com.supermarket.employee.repository.EmployeeRepository;
import com.supermarket.product.entity.Product;
import com.supermarket.product.repository.ProductRepository;
import com.supermarket.report.dto.*;
import com.supermarket.report.service.impl.ReportServiceImpl;
import com.supermarket.sale.entity.PaymentMethod;
import com.supermarket.sale.entity.Sale;
import com.supermarket.sale.entity.SaleItem;
import com.supermarket.sale.repository.SaleItemRepository;
import com.supermarket.sale.repository.SaleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock private SaleRepository saleRepository;
    @Mock private SaleItemRepository saleItemRepository;
    @Mock private CashierSessionRepository sessionRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private ProductRepository productRepository;
    @InjectMocks private ReportServiceImpl reportService;

    private Employee employee;
    private Product product;
    private CashierSession session;

    @BeforeEach
    void setUp() {
        employee = new Employee();
        ReflectionTestUtils.setField(employee, "id", 1L);
        employee.setUsername("cashier1");
        employee.setFullName("John Doe");
        employee.setRole(Role.CASHIER);

        product = new Product();
        ReflectionTestUtils.setField(product, "id", 1L);
        product.setSku("SKU-001");
        product.setNameAr("Laptop");
        product.setSellingPrice(new BigDecimal("999.99"));
        product.setStockQuantity(new BigDecimal("2"));
        product.setMinimumStockLevel(new BigDecimal("5"));
        product.setIsActive(true);

        session = new CashierSession();
        ReflectionTestUtils.setField(session, "id", 10L);
        session.setEmployee(employee);
        session.setOpenedAt(LocalDateTime.now().minusHours(8));
        session.setClosedAt(LocalDateTime.now());
        session.setOpeningCash(new BigDecimal("200.00"));
        session.setClosingCash(new BigDecimal("450.00"));
        session.setStatus(SessionStatus.CLOSED);
    }

    // --- getSalesReport ---

    @Test
    void getSalesReport_aggregatesTotalsAndGroupsByPaymentMethod() {
        Sale cashSale1 = buildSale(PaymentMethod.CASH, "100.00", "0.00");
        Sale cashSale2 = buildSale(PaymentMethod.CASH, "200.00", "10.00");
        Sale cardSale  = buildSale(PaymentMethod.CARD, "300.00", "0.00");

        when(saleRepository.findByCreatedAtBetween(any(), any()))
                .thenReturn(List.of(cashSale1, cashSale2, cardSale));

        SalesReportResponse result = reportService.getSalesReport(LocalDate.now(), LocalDate.now());

        assertThat(result.getTotalSales()).isEqualTo(3);
        assertThat(result.getTotalRevenue()).isEqualTo(new BigDecimal("600.00"));
        assertThat(result.getTotalDiscount()).isEqualTo(new BigDecimal("10.00"));
        assertThat(result.getSalesByPaymentMethod().get(PaymentMethod.CASH)).isEqualTo(2L);
        assertThat(result.getSalesByPaymentMethod().get(PaymentMethod.CARD)).isEqualTo(1L);
        assertThat(result.getRevenueByPaymentMethod().get(PaymentMethod.CASH))
                .isEqualTo(new BigDecimal("300.00"));
    }

    @Test
    void getSalesReport_noSales_returnsZeroes() {
        when(saleRepository.findByCreatedAtBetween(any(), any())).thenReturn(List.of());

        SalesReportResponse result = reportService.getSalesReport(LocalDate.now(), LocalDate.now());

        assertThat(result.getTotalSales()).isZero();
        assertThat(result.getTotalRevenue()).isEqualTo(BigDecimal.ZERO);
    }

    // --- getCashierSalesReport ---

    @Test
    void getCashierSalesReport_success() {
        Sale sale = buildSale(PaymentMethod.CASH, "500.00", "25.00");

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(saleRepository.findByEmployeeIdAndCreatedAtBetween(eq(1L), any(), any()))
                .thenReturn(List.of(sale));

        CashierSalesReportResponse result = reportService.getCashierSalesReport(
                1L, LocalDate.now().minusDays(7), LocalDate.now());

        assertThat(result.getEmployeeId()).isEqualTo(1L);
        assertThat(result.getUsername()).isEqualTo("cashier1");
        assertThat(result.getTotalSales()).isEqualTo(1);
        assertThat(result.getTotalRevenue()).isEqualTo(new BigDecimal("500.00"));
        assertThat(result.getTotalDiscount()).isEqualTo(new BigDecimal("25.00"));
    }

    @Test
    void getCashierSalesReport_employeeNotFound_throwsResourceNotFoundException() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.getCashierSalesReport(99L, LocalDate.now(), LocalDate.now()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // --- getProductSalesReport ---

    @Test
    void getProductSalesReport_groupsByProductAndSortsByRevenue() {
        SaleItem item1 = buildSaleItem(product, 2, "999.99");
        SaleItem item2 = buildSaleItem(product, 1, "999.99");

        when(saleItemRepository.findBySale_CreatedAtBetween(any(), any()))
                .thenReturn(List.of(item1, item2));

        List<ProductSalesReportResponse> result = reportService.getProductSalesReport(
                LocalDate.now(), LocalDate.now());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSku()).isEqualTo("SKU-001");
        assertThat(result.get(0).getTotalQuantitySold()).isEqualByComparingTo("3");
        assertThat(result.get(0).getTotalRevenue()).isEqualTo(new BigDecimal("2999.97"));
    }

    @Test
    void getProductSalesReport_noItems_returnsEmptyList() {
        when(saleItemRepository.findBySale_CreatedAtBetween(any(), any())).thenReturn(List.of());

        List<ProductSalesReportResponse> result = reportService.getProductSalesReport(
                LocalDate.now(), LocalDate.now());

        assertThat(result).isEmpty();
    }

    // --- getLowStockReport ---

    @Test
    void getLowStockReport_returnsLowStockItems() {
        when(productRepository.findLowStockProducts()).thenReturn(List.of(product));

        LowStockReportResponse result = reportService.getLowStockReport();

        assertThat(result.getTotalItems()).isEqualTo(1);
        assertThat(result.getItems().get(0).getSku()).isEqualTo("SKU-001");
        assertThat(result.getItems().get(0).getCurrentStock()).isEqualByComparingTo("2");
        assertThat(result.getItems().get(0).getMinimumStockLevel()).isEqualByComparingTo("5");
        assertThat(result.getItems().get(0).getDeficit()).isEqualByComparingTo("3");
        assertThat(result.getGeneratedAt()).isNotNull();
    }

    // --- getSessionSummaries ---

    @Test
    void getSessionSummaries_computesExpectedCashFromCashSales() {
        Sale cashSale = buildSale(PaymentMethod.CASH, "250.00", "0.00");
        cashSale.setSession(session);

        when(sessionRepository.findAll()).thenReturn(List.of(session));
        when(saleRepository.findBySessionId(10L)).thenReturn(List.of(cashSale));

        List<SessionSummaryReportResponse> result = reportService.getSessionSummaries();

        assertThat(result).hasSize(1);
        SessionSummaryReportResponse summary = result.get(0);
        assertThat(summary.getSessionId()).isEqualTo(10L);
        assertThat(summary.getTotalSales()).isEqualTo(1);
        assertThat(summary.getTotalRevenue()).isEqualTo(new BigDecimal("250.00"));
        assertThat(summary.getCashSalesCount()).isEqualTo(1);
        // expectedClosingCash = openingCash(200) + cashRevenue(250) = 450
        assertThat(summary.getExpectedClosingCash()).isEqualTo(new BigDecimal("450.00"));
    }

    @Test
    void getSessionSummary_notFound_throwsResourceNotFoundException() {
        when(sessionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.getSessionSummary(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // --- helpers ---

    private Sale buildSale(PaymentMethod method, String total, String discount) {
        Sale sale = new Sale();
        sale.setPaymentMethod(method);
        sale.setTotal(new BigDecimal(total));
        sale.setSubtotal(new BigDecimal(total));
        sale.setDiscount(new BigDecimal(discount));
        sale.setTax(BigDecimal.ZERO);
        sale.setEmployee(employee);
        sale.setSession(session);
        return sale;
    }

    private SaleItem buildSaleItem(Product p, int qty, String unitPrice) {
        SaleItem item = new SaleItem();
        item.setProduct(p);
        item.setQuantity(BigDecimal.valueOf(qty));
        item.setUnitPrice(new BigDecimal(unitPrice));
        item.setTotalPrice(new BigDecimal(unitPrice).multiply(BigDecimal.valueOf(qty)));
        return item;
    }
}
