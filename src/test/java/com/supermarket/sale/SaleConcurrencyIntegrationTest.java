package com.supermarket.sale;

import com.supermarket.cashier.dto.request.OpenSessionRequest;
import com.supermarket.cashier.service.CashierSessionService;
import com.supermarket.category.entity.Category;
import com.supermarket.category.repository.CategoryRepository;
import com.supermarket.common.BaseIntegrationTest;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.entity.Role;
import com.supermarket.employee.repository.EmployeeRepository;
import com.supermarket.product.entity.Product;
import com.supermarket.product.entity.UnitOfMeasure;
import com.supermarket.product.repository.ProductRepository;
import com.supermarket.sale.dto.request.CreateSaleRequest;
import com.supermarket.sale.dto.request.SaleItemRequest;
import com.supermarket.sale.entity.PaymentMethod;
import com.supermarket.sale.repository.SaleRepository;
import com.supermarket.sale.service.SaleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Runs against a real PostgreSQL instance to prove that row locking and the
 * database constraints prevent overselling and invalid sale amounts.
 */
class SaleConcurrencyIntegrationTest extends BaseIntegrationTest {

    private static final int INITIAL_STOCK = 5;
    private static final int CONCURRENT_CASHIERS = 10;

    @Autowired private SaleService saleService;
    @Autowired private CashierSessionService sessionService;
    @Autowired private ProductRepository productRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private SaleRepository saleRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void concurrentSalesOfLastUnits_neverOversell() throws Exception {
        Product product = createProduct(INITIAL_STOCK);
        List<String> cashiers = new ArrayList<>();
        for (int i = 0; i < CONCURRENT_CASHIERS; i++) {
            cashiers.add(createCashierWithOpenSession());
        }

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(CONCURRENT_CASHIERS);
        List<Future<Boolean>> results = new ArrayList<>();
        for (String cashier : cashiers) {
            Callable<Boolean> sale = () -> {
                start.await();
                try {
                    saleService.create(saleRequest(product.getId(), 1), cashier);
                    return true;
                } catch (BusinessValidationException insufficientStock) {
                    return false;
                }
            };
            results.add(pool.submit(sale));
        }
        start.countDown();

        int succeeded = 0;
        for (Future<Boolean> result : results) {
            if (result.get(30, TimeUnit.SECONDS)) {
                succeeded++;
            }
        }
        pool.shutdown();

        assertThat(succeeded).isEqualTo(INITIAL_STOCK);
        assertThat(productRepository.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualByComparingTo("0");
        Integer unitsSold = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(quantity), 0) FROM sale_items WHERE product_id = ?", Integer.class, product.getId());
        assertThat(unitsSold).isEqualTo(INITIAL_STOCK);
    }

    @Test
    void duplicateLinesExceedingStockTogether_areRejectedAndStockUnchanged() {
        Product product = createProduct(10);
        String cashier = createCashierWithOpenSession();

        CreateSaleRequest request = new CreateSaleRequest();
        request.setPaymentMethod(PaymentMethod.CASH);
        request.setItems(List.of(item(product.getId(), 6), item(product.getId(), 5)));

        assertThatThrownBy(() -> saleService.create(request, cashier))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Insufficient stock");

        assertThat(productRepository.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualByComparingTo("10");
    }

    @Test
    void discountGreaterThanSubtotal_isRejectedAndNothingPersisted() {
        Product product = createProduct(10);
        String cashier = createCashierWithOpenSession();
        long salesBefore = saleRepository.count();

        CreateSaleRequest request = saleRequest(product.getId(), 1); // subtotal 10.00
        request.setDiscount(new BigDecimal("10.01"));

        assertThatThrownBy(() -> saleService.create(request, cashier))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("cannot be more than the subtotal");

        assertThat(saleRepository.count()).isEqualTo(salesBefore);
        assertThat(productRepository.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualByComparingTo("10");
    }

    @Test
    void database_rejectsNegativeStock() {
        Product product = createProduct(1);

        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE products SET stock_quantity = -1 WHERE id = ?", product.getId()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("chk_products_stock_quantity_non_negative");
    }

    @Test
    void database_rejectsDiscountGreaterThanSubtotal() {
        Product product = createProduct(10);
        String cashier = createCashierWithOpenSession();
        Long saleId = saleService.create(saleRequest(product.getId(), 1), cashier).getId();

        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE sales SET discount = subtotal + 1 WHERE id = ?", saleId))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("chk_sales_amounts_valid");
    }

    private Product createProduct(int stock) {
        Category category = new Category();
        category.setNameAr("فئة " + uniqueSuffix());
        categoryRepository.save(category);

        Product product = new Product();
        product.setSku("SKU-" + uniqueSuffix());
        product.setNameAr("Product " + uniqueSuffix());
        product.setSellingPrice(new BigDecimal("10.00"));
        product.setCostPrice(new BigDecimal("6.00"));
        product.setStockQuantity(BigDecimal.valueOf(stock));
        product.setMinimumStockLevel(new BigDecimal("0"));
        product.setUnitOfMeasure(UnitOfMeasure.PIECE);
        product.setCategory(category);
        product.setIsActive(true);
        return productRepository.save(product);
    }

    private String createCashierWithOpenSession() {
        Employee cashier = new Employee();
        cashier.setUsername("cashier-" + uniqueSuffix());
        cashier.setFullName("Concurrent Cashier");
        cashier.setPasswordHash("not-used");
        cashier.setRole(Role.CASHIER);
        employeeRepository.save(cashier);

        OpenSessionRequest open = new OpenSessionRequest();
        open.setOpeningCash(new BigDecimal("100.00"));
        sessionService.openSession(cashier.getUsername(), open);
        return cashier.getUsername();
    }

    private static CreateSaleRequest saleRequest(Long productId, int quantity) {
        CreateSaleRequest request = new CreateSaleRequest();
        request.setPaymentMethod(PaymentMethod.CASH);
        request.setItems(List.of(item(productId, quantity)));
        return request;
    }

    private static SaleItemRequest item(Long productId, int quantity) {
        SaleItemRequest item = new SaleItemRequest();
        item.setProductId(productId);
        item.setQuantity(BigDecimal.valueOf(quantity));
        return item;
    }

    private static String uniqueSuffix() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
