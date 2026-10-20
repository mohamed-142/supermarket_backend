package com.supermarket.product.service;

import com.supermarket.category.entity.Category;
import com.supermarket.category.repository.CategoryRepository;
import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.product.dto.request.CreateProductRequest;
import com.supermarket.product.dto.request.UpdateProductRequest;
import com.supermarket.product.dto.response.ProductResponse;
import com.supermarket.product.entity.Product;
import com.supermarket.product.entity.UnitOfMeasure;
import com.supermarket.product.mapper.ProductMapper;
import com.supermarket.product.repository.ProductRepository;
import com.supermarket.product.service.impl.ProductServiceImpl;
import com.supermarket.stock.service.StockMovementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private ProductMapper productMapper;
    @Mock private StockMovementService stockMovementService;
    @InjectMocks private ProductServiceImpl productService;

    private Product product;
    private Category category;
    private ProductResponse productResponse;
    private CreateProductRequest createRequest;
    private UpdateProductRequest updateRequest;

    @BeforeEach
    void setUp() {
        category = new Category();
        ReflectionTestUtils.setField(category, "id", 1L);
        category.setNameAr("Electronics");

        product = new Product();
        ReflectionTestUtils.setField(product, "id", 1L);
        product.setSku("SKU-001");
        product.setNameAr("Laptop");
        product.setSellingPrice(new BigDecimal("999.99"));
        product.setCostPrice(new BigDecimal("750.00"));
        product.setStockQuantity(new BigDecimal("10"));
        product.setMinimumStockLevel(new BigDecimal("2"));
        product.setUnitOfMeasure(UnitOfMeasure.PIECE);
        product.setCategory(category);
        product.setIsActive(true);

        productResponse = ProductResponse.builder()
                .id(1L)
                .sku("SKU-001")
                .nameAr("Laptop")
                .sellingPrice(new BigDecimal("999.99"))
                .costPrice(new BigDecimal("750.00"))
                .stockQuantity(new BigDecimal("10"))
                .minimumStockLevel(new BigDecimal("2"))
                .unitOfMeasure(UnitOfMeasure.PIECE)
                .categoryId(1L)
                .categoryNameAr("Electronics")
                .isActive(true)
                .build();

        createRequest = new CreateProductRequest();
        createRequest.setSku("SKU-001");
        createRequest.setNameAr("Laptop");
        createRequest.setSellingPrice(new BigDecimal("999.99"));
        createRequest.setCostPrice(new BigDecimal("750.00"));
        createRequest.setStockQuantity(new BigDecimal("10"));
        createRequest.setMinimumStockLevel(new BigDecimal("2"));
        createRequest.setUnitOfMeasure(UnitOfMeasure.PIECE);
        createRequest.setCategoryId(1L);

        updateRequest = new UpdateProductRequest();
        updateRequest.setSku("SKU-001");
        updateRequest.setNameAr("Updated Laptop");
        updateRequest.setSellingPrice(new BigDecimal("1099.99"));
        updateRequest.setCostPrice(new BigDecimal("800.00"));
        updateRequest.setMinimumStockLevel(new BigDecimal("2"));
        updateRequest.setUnitOfMeasure(UnitOfMeasure.PIECE);
        updateRequest.setCategoryId(1L);
        updateRequest.setIsActive(true);
    }

    // --- create ---

    @Test
    void create_success() {
        when(productRepository.existsBySku("SKU-001")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productMapper.toEntity(createRequest)).thenReturn(product);
        when(productRepository.save(product)).thenReturn(product);
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        ProductResponse result = productService.create(createRequest, "admin");

        assertThat(result.getSku()).isEqualTo("SKU-001");
        assertThat(result.getCategoryId()).isEqualTo(1L);
        verify(productRepository).save(any(Product.class));
        verify(stockMovementService).recordOpeningBalance(product, new BigDecimal("10"), "admin");
    }

    @Test
    void create_duplicateSku_throwsDuplicateResourceException() {
        when(productRepository.existsBySku("SKU-001")).thenReturn(true);

        assertThatThrownBy(() -> productService.create(createRequest, "admin"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("SKU-001");

        verify(productRepository, never()).save(any());
    }

    @Test
    void create_duplicateBarcode_throwsDuplicateResourceException() {
        createRequest.setBarcode("123456789");
        when(productRepository.existsBySku("SKU-001")).thenReturn(false);
        when(productRepository.existsByBarcode("123456789")).thenReturn(true);

        assertThatThrownBy(() -> productService.create(createRequest, "admin"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("123456789");

        verify(productRepository, never()).save(any());
    }

    @Test
    void create_categoryNotFound_throwsResourceNotFoundException() {
        when(productRepository.existsBySku("SKU-001")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.create(createRequest, "admin"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category");
    }

    // --- findById ---

    @Test
    void findById_success() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        ProductResponse result = productService.findById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getSku()).isEqualTo("SKU-001");
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // --- findAll ---

    @Test
    void findAll_success() {
        Pageable pageable = PageRequest.of(0, 25);
        Page<Product> page = new PageImpl<>(List.of(product));

        when(productRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class), any(Pageable.class)))
                .thenReturn(page);
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        PagedResponse<ProductResponse> result = productService.findAll(null, null, null, pageable);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getSku()).isEqualTo("SKU-001");
    }

    // --- update ---

    @Test
    void update_success() {
        ProductResponse updated = ProductResponse.builder()
                .id(1L).sku("SKU-001").nameAr("Updated Laptop").isActive(true).build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.existsBySkuAndIdNot("SKU-001", 1L)).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.save(product)).thenReturn(product);
        when(productMapper.toResponse(product)).thenReturn(updated);

        ProductResponse result = productService.update(1L, updateRequest);

        assertThat(result.getNameAr()).isEqualTo("Updated Laptop");
        verify(productMapper).updateEntity(updateRequest, product);
    }

    @Test
    void update_notFound_throwsResourceNotFoundException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(99L, updateRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void update_duplicateSku_throwsDuplicateResourceException() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.existsBySkuAndIdNot("SKU-001", 1L)).thenReturn(true);

        assertThatThrownBy(() -> productService.update(1L, updateRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("SKU-001");

        verify(productRepository, never()).save(any());
    }

    // --- delete (soft) ---

    @Test
    void delete_success_deactivatesProduct() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.delete(1L);

        assertThat(product.getIsActive()).isFalse();
        verify(productRepository).save(product);
        verify(productRepository, never()).deleteById(any());
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // --- findByBarcode ---

    @Test
    void findByBarcode_success() {
        when(productRepository.findByBarcode("6221234567890")).thenReturn(Optional.of(product));
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        assertThat(productService.findByBarcode("6221234567890").getSku()).isEqualTo("SKU-001");
    }

    @Test
    void findByBarcode_notFound_throwsResourceNotFoundException() {
        when(productRepository.findByBarcode("000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findByBarcode("000"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("barcode 000");
    }

    // --- findLowStock ---

    @Test
    void findLowStock_returnsMappedProducts() {
        when(productRepository.findLowStockProducts()).thenReturn(List.of(product));
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        assertThat(productService.findLowStock()).containsExactly(productResponse);
    }

    @Test
    void findLowStock_noneBelowMinimum_returnsEmptyList() {
        when(productRepository.findLowStockProducts()).thenReturn(List.of());

        assertThat(productService.findLowStock()).isEmpty();
    }

    // --- update: remaining rules ---

    @Test
    void update_duplicateBarcode_throwsDuplicateResourceException() {
        updateRequest.setBarcode("6221234567890");
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.existsBySkuAndIdNot("SKU-001", 1L)).thenReturn(false);
        when(productRepository.existsByBarcodeAndIdNot("6221234567890", 1L)).thenReturn(true);

        assertThatThrownBy(() -> productService.update(1L, updateRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("barcode");
        verify(productRepository, never()).save(any());
    }

    @Test
    void update_categoryNotFound_throwsResourceNotFoundException() {
        updateRequest.setCategoryId(99L);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.existsBySkuAndIdNot("SKU-001", 1L)).thenReturn(false);
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(1L, updateRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category #");
    }

    @Test
    void create_blankBarcode_skipsBarcodeUniquenessCheck() {
        createRequest.setBarcode("  ");
        when(productRepository.existsBySku("SKU-001")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productMapper.toEntity(createRequest)).thenReturn(product);
        when(productRepository.save(product)).thenReturn(product);
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        productService.create(createRequest, "admin");

        verify(productRepository, never()).existsByBarcode(any());
    }
}
