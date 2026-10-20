package com.supermarket.product.service.impl;

import com.supermarket.category.entity.Category;
import com.supermarket.category.repository.CategoryRepository;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.util.ArabicSearch;
import com.supermarket.product.dto.request.CreateProductRequest;
import com.supermarket.product.dto.request.UpdateProductRequest;
import com.supermarket.product.dto.response.ProductResponse;
import com.supermarket.product.dto.response.ProductScanResponse;
import com.supermarket.product.entity.Product;
import com.supermarket.product.entity.UnitOfMeasure;
import com.supermarket.product.mapper.ProductMapper;
import com.supermarket.product.repository.ProductRepository;
import com.supermarket.product.scale.ScaleBarcodeParser;
import com.supermarket.product.scale.ScaleBarcodeProperties;
import com.supermarket.product.scale.ScaleLabel;
import com.supermarket.product.service.ProductService;
import com.supermarket.stock.service.StockMovementService;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;
    private final ScaleBarcodeProperties scaleBarcodeProperties;
    private final ScaleBarcodeParser scaleBarcodeParser;
    private final StockMovementService stockMovementService;

    @Override
    @Transactional
    public ProductResponse create(CreateProductRequest request, String currentUsername) {
        if (productRepository.existsBySku(request.getSku())) {
            throw new DuplicateResourceException(ErrorMessage.PRODUCT_SKU_TAKEN, request.getSku());
        }

        if (hasBarcode(request.getBarcode()) && productRepository.existsByBarcode(request.getBarcode())) {
            throw new DuplicateResourceException(ErrorMessage.PRODUCT_BARCODE_TAKEN, request.getBarcode());
        }

        validateUnitRules(request.getSku(), request.getUnitOfMeasure(),
                request.getStockQuantity(), request.getMinimumStockLevel());

        Category category = resolveCategory(request.getCategoryId());

        Product product = productMapper.toEntity(request);
        product.setCategory(category);
        product.setIsActive(true);
        // Stock only arrives through a movement, so the starting stock is recorded as received
        product.setStockQuantity(BigDecimal.ZERO);

        Product saved = productRepository.save(product);
        stockMovementService.recordOpeningBalance(saved, request.getStockQuantity(), currentUsername);
        log.info("Product created with id={}, sku={}", saved.getId(), saved.getSku());
        return productMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return productRepository.findById(id)
                .map(productMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.PRODUCT_NOT_FOUND, id));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse findByBarcode(String barcode) {
        return productRepository.findByBarcode(barcode)
                .map(productMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.PRODUCT_BARCODE_NOT_FOUND, barcode));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductScanResponse scan(String code) {
        // A product's own barcode always wins, even if it happens to look like a scale label
        Optional<Product> byBarcode = productRepository.findByBarcode(code);
        if (byBarcode.isPresent()) {
            return productMapper.toScanResponse(byBarcode.get(), null, false);
        }
        ScaleLabel label = scaleBarcodeParser.parse(code)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.SCAN_NO_MATCH, code));
        Product product = productRepository.findBySku(label.itemCode())
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorMessage.SCALE_LABEL_UNKNOWN_SKU, label.itemCode()));
        BigDecimal quantity = label.quantityIn(product.getUnitOfMeasure(), product.getSellingPrice());
        return productMapper.toScanResponse(product, quantity, true);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> findAll(String search, Long categoryId, Boolean activeOnly, Pageable pageable) {
        Specification<Product> spec = buildSpec(search, categoryId, activeOnly);
        Page<ProductResponse> page = productRepository.findAll(spec, pageable).map(productMapper::toResponse);
        return PagedResponse.of(page);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> findLowStock() {
        List<ProductResponse> result = productRepository.findLowStockProducts().stream()
                .map(productMapper::toResponse)
                .toList();
        if (!result.isEmpty()) {
            log.warn("Low stock query returned {} product(s) at or below minimum stock level", result.size());
        }
        return result;
    }

    @Override
    @Transactional
    public ProductResponse update(Long id, UpdateProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.PRODUCT_NOT_FOUND, id));

        if (productRepository.existsBySkuAndIdNot(request.getSku(), id)) {
            throw new DuplicateResourceException(ErrorMessage.PRODUCT_SKU_TAKEN, request.getSku());
        }

        if (hasBarcode(request.getBarcode()) && productRepository.existsByBarcodeAndIdNot(request.getBarcode(), id)) {
            throw new DuplicateResourceException(ErrorMessage.PRODUCT_BARCODE_TAKEN, request.getBarcode());
        }

        // Stock is not edited here (only through stock movements), but it must still fit the unit
        validateUnitRules(request.getSku(), request.getUnitOfMeasure(),
                product.getStockQuantity(), request.getMinimumStockLevel());

        Category category = resolveCategory(request.getCategoryId());

        productMapper.updateEntity(request, product);
        product.setCategory(category);

        log.info("Product updated with id={}", id);
        return productMapper.toResponse(productRepository.save(product));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.PRODUCT_NOT_FOUND, id));
        product.setIsActive(false);
        productRepository.save(product);
        log.info("Product deactivated with id={}", id);
    }

    private Specification<Product> buildSpec(String search, Long categoryId, Boolean activeOnly) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + ArabicSearch.fold(search.strip().toLowerCase()) + "%";
                predicates.add(cb.or(
                        cb.like(foldArabic(cb, root.get("nameAr")), pattern),
                        cb.like(cb.lower(root.get("nameEn")), pattern),
                        cb.like(cb.lower(root.get("sku")), pattern),
                        cb.like(root.get("barcode"), pattern)
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (Boolean.TRUE.equals(activeOnly)) {
                predicates.add(cb.isTrue(root.get("isActive")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /** The stored Arabic name spelled the way {@link ArabicSearch#fold} spells the search text. */
    private static Expression<String> foldArabic(CriteriaBuilder cb, Expression<String> name) {
        return cb.function("translate", String.class,
                name, cb.literal(ArabicSearch.VARIANTS), cb.literal(ArabicSearch.FOLDED));
    }

    /**
     * Weighed products are identified on scale labels by their SKU, so it must fit the label's item code.
     * Products counted in whole units cannot hold fractional stock.
     */
    private void validateUnitRules(String sku, UnitOfMeasure unit, BigDecimal stock, BigDecimal minimumStock) {
        if (unit.isFractional() && !scaleBarcodeProperties.isValidItemCode(sku)) {
            throw new BusinessValidationException(
                    ErrorMessage.PRODUCT_WEIGHED_SKU_FORMAT, scaleBarcodeProperties.itemCodeLength());
        }
        if (!unit.accepts(stock) || !unit.accepts(minimumStock)) {
            throw new BusinessValidationException(ErrorMessage.PRODUCT_STOCK_NOT_WHOLE);
        }
    }

    private Category resolveCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.CATEGORY_NOT_FOUND, categoryId));
    }

    private boolean hasBarcode(String barcode) {
        return barcode != null && !barcode.isBlank();
    }
}
