package com.supermarket.sale.service;

import com.supermarket.cashier.entity.CashierSession;
import com.supermarket.cashier.entity.SessionStatus;
import com.supermarket.cashier.repository.CashierSessionRepository;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.entity.Role;
import com.supermarket.employee.repository.EmployeeRepository;
import com.supermarket.product.entity.Product;
import com.supermarket.product.entity.UnitOfMeasure;
import com.supermarket.product.repository.ProductRepository;
import com.supermarket.sale.dto.request.CreateSaleRequest;
import com.supermarket.sale.dto.request.SaleItemRequest;
import com.supermarket.sale.dto.response.SaleResponse;
import com.supermarket.sale.entity.PaymentMethod;
import com.supermarket.sale.entity.Sale;
import com.supermarket.sale.mapper.SaleMapper;
import com.supermarket.sale.repository.SaleRepository;
import com.supermarket.sale.service.impl.SaleServiceImpl;
import com.supermarket.stock.service.StockMovementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SaleServiceTest {

    @Mock private SaleRepository saleRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private CashierSessionRepository sessionRepository;
    @Mock private ProductRepository productRepository;
    @Mock private SaleMapper saleMapper;
    @Mock private StockMovementService stockMovementService;
    @InjectMocks private SaleServiceImpl saleService;

    private Employee employee;
    private CashierSession openSession;
    private Product product;
    private SaleResponse saleResponse;
    private CreateSaleRequest createRequest;

    @BeforeEach
    void setUp() {
        employee = new Employee();
        ReflectionTestUtils.setField(employee, "id", 1L);
        employee.setUsername("cashier1");
        employee.setRole(Role.CASHIER);

        openSession = new CashierSession();
        ReflectionTestUtils.setField(openSession, "id", 10L);
        openSession.setEmployee(employee);
        openSession.setStatus(SessionStatus.OPEN);
        openSession.setOpeningCash(new BigDecimal("200.00"));

        product = new Product();
        product.setUnitOfMeasure(UnitOfMeasure.PIECE);
        ReflectionTestUtils.setField(product, "id", 1L);
        product.setNameAr("Laptop");
        product.setSku("SKU-001");
        product.setSellingPrice(new BigDecimal("999.99"));
        product.setStockQuantity(new BigDecimal("10"));
        product.setMinimumStockLevel(new BigDecimal("2"));
        product.setIsActive(true);

        saleResponse = SaleResponse.builder()
                .id(1L)
                .receiptNumber("REC-20240101-ABCD1234")
                .employeeId(1L)
                .sessionId(10L)
                .subtotal(new BigDecimal("999.99"))
                .discount(BigDecimal.ZERO)
                .tax(BigDecimal.ZERO)
                .total(new BigDecimal("999.99"))
                .paymentMethod(PaymentMethod.CASH)
                .items(List.of())
                .build();

        SaleItemRequest itemRequest = new SaleItemRequest();
        itemRequest.setProductId(1L);
        itemRequest.setQuantity(new BigDecimal("1"));

        createRequest = new CreateSaleRequest();
        createRequest.setItems(List.of(itemRequest));
        createRequest.setPaymentMethod(PaymentMethod.CASH);
    }

    // --- create ---

    @Test
    void create_success() {
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatusForUpdate(1L, SessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(productRepository.findAllByIdForUpdate(any())).thenReturn(List.of(product));
        when(saleRepository.save(any(Sale.class))).thenAnswer(inv -> {
            Sale s = inv.getArgument(0);
            ReflectionTestUtils.setField(s, "id", 1L);
            return s;
        });
        when(saleMapper.toResponse(any(Sale.class))).thenReturn(saleResponse);

        SaleResponse result = saleService.create(createRequest, "cashier1");

        assertThat(result.getTotal()).isEqualTo(new BigDecimal("999.99"));
        assertThat(recordedSale(product)).isEqualByComparingTo("1");
        verify(saleRepository).save(any(Sale.class));
    }

    @Test
    void create_noOpenSession_throwsBusinessValidationException() {
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatusForUpdate(1L, SessionStatus.OPEN))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> saleService.create(createRequest, "cashier1"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("no open session");

        verify(saleRepository, never()).save(any());
    }

    @Test
    void create_productNotFound_throwsResourceNotFoundException() {
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatusForUpdate(1L, SessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(productRepository.findAllByIdForUpdate(any())).thenReturn(List.of());

        assertThatThrownBy(() -> saleService.create(createRequest, "cashier1"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product #");
    }

    @Test
    void create_productInactive_throwsBusinessValidationException() {
        product.setIsActive(false);
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatusForUpdate(1L, SessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(productRepository.findAllByIdForUpdate(any())).thenReturn(List.of(product));

        assertThatThrownBy(() -> saleService.create(createRequest, "cashier1"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("not available");
    }

    @Test
    void create_insufficientStock_throwsBusinessValidationException() {
        product.setStockQuantity(new BigDecimal("0"));
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatusForUpdate(1L, SessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(productRepository.findAllByIdForUpdate(any())).thenReturn(List.of(product));

        assertThatThrownBy(() -> saleService.create(createRequest, "cashier1"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    void create_withDiscount_calculatesCorrectTotal() {
        createRequest.setDiscount(new BigDecimal("99.99"));

        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatusForUpdate(1L, SessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(productRepository.findAllByIdForUpdate(any())).thenReturn(List.of(product));
        when(saleRepository.save(any(Sale.class))).thenAnswer(inv -> {
            Sale s = inv.getArgument(0);
            ReflectionTestUtils.setField(s, "id", 1L);
            assertThat(s.getTotal()).isEqualTo(new BigDecimal("900.00")); // 999.99 - 99.99
            return s;
        });
        when(saleMapper.toResponse(any(Sale.class))).thenReturn(saleResponse);

        saleService.create(createRequest, "cashier1");
        verify(saleRepository).save(any(Sale.class));
    }

    @Test
    void create_duplicateProductLines_areMergedIntoOneItemAndStockCheckedOnTotal() {
        createRequest.setItems(List.of(item(1L, 4), item(1L, 3)));

        stubOpenSession();
        when(productRepository.findAllByIdForUpdate(any())).thenReturn(List.of(product));
        when(saleRepository.save(any(Sale.class))).thenAnswer(inv -> inv.getArgument(0));
        when(saleMapper.toResponse(any(Sale.class))).thenReturn(saleResponse);

        saleService.create(createRequest, "cashier1");

        ArgumentCaptor<Sale> saved = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(saved.capture());
        assertThat(saved.getValue().getItems()).hasSize(1);
        assertThat(saved.getValue().getItems().get(0).getQuantity()).isEqualByComparingTo("7");
        assertThat(saved.getValue().getSubtotal()).isEqualByComparingTo("6999.93");
        assertThat(recordedSale(product)).isEqualByComparingTo("7");
    }

    @Test
    void create_duplicateProductLinesExceedingStockTogether_throwsBusinessValidationException() {
        // each line alone fits in stock (10), but together they do not
        createRequest.setItems(List.of(item(1L, 6), item(1L, 5)));

        stubOpenSession();
        when(productRepository.findAllByIdForUpdate(any())).thenReturn(List.of(product));

        assertThatThrownBy(() -> saleService.create(createRequest, "cashier1"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("10 available, 11 requested");

        assertThat(product.getStockQuantity()).isEqualByComparingTo("10");
        verify(saleRepository, never()).save(any());
    }

    @Test
    void create_locksEachDistinctProductOnce() {
        Product milk = new Product();
        milk.setUnitOfMeasure(UnitOfMeasure.PIECE);
        ReflectionTestUtils.setField(milk, "id", 2L);
        milk.setNameAr("Milk");
        milk.setSellingPrice(new BigDecimal("2.50"));
        milk.setStockQuantity(new BigDecimal("50"));
        milk.setMinimumStockLevel(new BigDecimal("5"));
        milk.setIsActive(true);
        createRequest.setItems(List.of(item(2L, 1), item(1L, 1), item(2L, 2)));

        stubOpenSession();
        when(productRepository.findAllByIdForUpdate(any())).thenReturn(List.of(product, milk));
        when(saleRepository.save(any(Sale.class))).thenAnswer(inv -> inv.getArgument(0));
        when(saleMapper.toResponse(any(Sale.class))).thenReturn(saleResponse);

        saleService.create(createRequest, "cashier1");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<Long>> ids = ArgumentCaptor.forClass(Collection.class);
        verify(productRepository).findAllByIdForUpdate(ids.capture());
        assertThat(ids.getValue()).containsExactlyInAnyOrder(1L, 2L);
        assertThat(recordedSale(milk)).isEqualByComparingTo("3");
        assertThat(recordedSale(product)).isEqualByComparingTo("1");
    }

    @Test
    void create_discountGreaterThanSubtotal_throwsBusinessValidationException() {
        createRequest.setDiscount(new BigDecimal("1000.00")); // subtotal is 999.99

        stubOpenSession();
        when(productRepository.findAllByIdForUpdate(any())).thenReturn(List.of(product));

        assertThatThrownBy(() -> saleService.create(createRequest, "cashier1"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("cannot be more than the subtotal");

        assertThat(product.getStockQuantity()).isEqualByComparingTo("10");
        verify(saleRepository, never()).save(any());
    }

    @Test
    void create_discountEqualToSubtotal_producesZeroTotal() {
        createRequest.setDiscount(new BigDecimal("999.99"));

        stubOpenSession();
        when(productRepository.findAllByIdForUpdate(any())).thenReturn(List.of(product));
        when(saleRepository.save(any(Sale.class))).thenAnswer(inv -> inv.getArgument(0));
        when(saleMapper.toResponse(any(Sale.class))).thenReturn(saleResponse);

        saleService.create(createRequest, "cashier1");

        ArgumentCaptor<Sale> saved = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(saved.capture());
        assertThat(saved.getValue().getTotal()).isEqualByComparingTo("0.00");
    }

    @Test
    void create_stockReachesMinimumLevel_stillSucceeds() {
        product.setStockQuantity(new BigDecimal("3"));
        createRequest.setItems(List.of(item(1L, 3)));

        stubOpenSession();
        when(productRepository.findAllByIdForUpdate(any())).thenReturn(List.of(product));
        when(saleRepository.save(any(Sale.class))).thenAnswer(inv -> inv.getArgument(0));
        when(saleMapper.toResponse(any(Sale.class))).thenReturn(saleResponse);

        saleService.create(createRequest, "cashier1");

        assertThat(recordedSale(product)).isEqualByComparingTo("3");
    }

    @Test
    void create_employeeNotFound_throwsResourceNotFoundException() {
        when(employeeRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> saleService.create(createRequest, "ghost"))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(saleRepository, never()).save(any());
    }

    @Test
    void create_generatesReceiptNumberAndPriceSnapshot() {
        stubOpenSession();
        when(productRepository.findAllByIdForUpdate(any())).thenReturn(List.of(product));
        when(saleRepository.save(any(Sale.class))).thenAnswer(inv -> inv.getArgument(0));
        when(saleMapper.toResponse(any(Sale.class))).thenReturn(saleResponse);

        saleService.create(createRequest, "cashier1");

        ArgumentCaptor<Sale> saved = ArgumentCaptor.forClass(Sale.class);
        verify(saleRepository).save(saved.capture());
        assertThat(saved.getValue().getReceiptNumber()).matches("REC-\\d{8}-[0-9A-F]{8}");
        assertThat(saved.getValue().getSession()).isSameAs(openSession);
        assertThat(saved.getValue().getItems().get(0).getUnitPrice()).isEqualByComparingTo("999.99");
    }

    // --- findById ---

    @Test
    void findById_success() {
        Sale sale = new Sale();
        ReflectionTestUtils.setField(sale, "id", 1L);
        when(saleRepository.findById(1L)).thenReturn(Optional.of(sale));
        when(saleMapper.toResponse(sale)).thenReturn(saleResponse);

        SaleResponse result = saleService.findById(1L);
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(saleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> saleService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // --- findByReceiptNumber ---

    @Test
    void findByReceiptNumber_success() {
        Sale sale = new Sale();
        sale.setReceiptNumber("REC-20240101-ABCD1234");
        when(saleRepository.findByReceiptNumber("REC-20240101-ABCD1234")).thenReturn(Optional.of(sale));
        when(saleMapper.toResponse(sale)).thenReturn(saleResponse);

        SaleResponse result = saleService.findByReceiptNumber("REC-20240101-ABCD1234");
        assertThat(result.getReceiptNumber()).isEqualTo("REC-20240101-ABCD1234");
    }

    // --- findAll ---

    @Test
    void findAll_success() {
        Sale sale = new Sale();
        var pageable = PageRequest.of(0, 25);
        when(saleRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(sale), pageable, 1));
        when(saleMapper.toResponse(sale)).thenReturn(saleResponse);

        PagedResponse<SaleResponse> result = saleService.findAll(pageable);
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getMeta().getTotalElements()).isEqualTo(1);
    }

    @Test
    void findByReceiptNumber_notFound_throwsResourceNotFoundException() {
        when(saleRepository.findByReceiptNumber("NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> saleService.findByReceiptNumber("NOPE"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("NOPE");
    }

    @Test
    void findBySession_success() {
        Sale sale = new Sale();
        when(saleRepository.findBySessionId(10L)).thenReturn(List.of(sale));
        when(saleMapper.toResponse(sale)).thenReturn(saleResponse);

        assertThat(saleService.findBySession(10L)).containsExactly(saleResponse);
    }

    @Test
    void findByEmployee_success() {
        Sale sale = new Sale();
        var pageable = PageRequest.of(0, 25);
        when(saleRepository.findByEmployeeId(1L, pageable)).thenReturn(new PageImpl<>(List.of(sale), pageable, 1));
        when(saleMapper.toResponse(sale)).thenReturn(saleResponse);

        PagedResponse<SaleResponse> result = saleService.findByEmployee(1L, pageable);
        assertThat(result.getItems()).containsExactly(saleResponse);
    }

    private void stubOpenSession() {
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatusForUpdate(1L, SessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
    }

    private static SaleItemRequest item(Long productId, int quantity) {
        SaleItemRequest request = new SaleItemRequest();
        request.setProductId(productId);
        request.setQuantity(BigDecimal.valueOf(quantity));
        return request;
    }

    /** The quantity the sale asked the stock service to take out for {@code product}. */
    private BigDecimal recordedSale(Product product) {
        ArgumentCaptor<BigDecimal> quantity = ArgumentCaptor.forClass(BigDecimal.class);
        verify(stockMovementService).recordSale(eq(product), quantity.capture(), any(), any());
        return quantity.getValue();
    }
}
