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
import com.supermarket.product.repository.ProductRepository;
import com.supermarket.sale.dto.request.CreateSaleRequest;
import com.supermarket.sale.dto.request.SaleItemRequest;
import com.supermarket.sale.dto.response.SaleResponse;
import com.supermarket.sale.entity.PaymentMethod;
import com.supermarket.sale.entity.Sale;
import com.supermarket.sale.mapper.SaleMapper;
import com.supermarket.sale.repository.SaleRepository;
import com.supermarket.sale.service.impl.SaleServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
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
        ReflectionTestUtils.setField(product, "id", 1L);
        product.setName("Laptop");
        product.setSku("SKU-001");
        product.setSellingPrice(new BigDecimal("999.99"));
        product.setStockQuantity(10);
        product.setMinimumStockLevel(2);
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
        itemRequest.setQuantity(1);

        createRequest = new CreateSaleRequest();
        createRequest.setItems(List.of(itemRequest));
        createRequest.setPaymentMethod(PaymentMethod.CASH);
    }

    // --- create ---

    @Test
    void create_success() {
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatus(1L, SessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(saleRepository.save(any(Sale.class))).thenAnswer(inv -> {
            Sale s = inv.getArgument(0);
            ReflectionTestUtils.setField(s, "id", 1L);
            return s;
        });
        when(saleMapper.toResponse(any(Sale.class))).thenReturn(saleResponse);
        when(productRepository.save(any())).thenReturn(product);

        SaleResponse result = saleService.create(createRequest, "cashier1");

        assertThat(result.getTotal()).isEqualTo(new BigDecimal("999.99"));
        assertThat(product.getStockQuantity()).isEqualTo(9); // decremented
        verify(saleRepository).save(any(Sale.class));
    }

    @Test
    void create_noOpenSession_throwsBusinessValidationException() {
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatus(1L, SessionStatus.OPEN))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> saleService.create(createRequest, "cashier1"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("No open session");

        verify(saleRepository, never()).save(any());
    }

    @Test
    void create_productNotFound_throwsResourceNotFoundException() {
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatus(1L, SessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> saleService.create(createRequest, "cashier1"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product not found");
    }

    @Test
    void create_productInactive_throwsBusinessValidationException() {
        product.setIsActive(false);
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatus(1L, SessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> saleService.create(createRequest, "cashier1"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("not available");
    }

    @Test
    void create_insufficientStock_throwsBusinessValidationException() {
        product.setStockQuantity(0);
        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatus(1L, SessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> saleService.create(createRequest, "cashier1"))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    void create_withDiscount_calculatesCorrectTotal() {
        createRequest.setDiscount(new BigDecimal("99.99"));

        when(employeeRepository.findByUsername("cashier1")).thenReturn(Optional.of(employee));
        when(sessionRepository.findByEmployeeIdAndStatus(1L, SessionStatus.OPEN))
                .thenReturn(Optional.of(openSession));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(saleRepository.save(any(Sale.class))).thenAnswer(inv -> {
            Sale s = inv.getArgument(0);
            ReflectionTestUtils.setField(s, "id", 1L);
            assertThat(s.getTotal()).isEqualTo(new BigDecimal("900.00")); // 999.99 - 99.99
            return s;
        });
        when(saleMapper.toResponse(any(Sale.class))).thenReturn(saleResponse);
        when(productRepository.save(any())).thenReturn(product);

        saleService.create(createRequest, "cashier1");
        verify(saleRepository).save(any(Sale.class));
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
}
