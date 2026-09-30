package com.supermarket.product.service.impl;

import com.supermarket.category.entity.Category;
import com.supermarket.category.repository.CategoryRepository;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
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

    @Override
    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        if (productRepository.existsBySku(request.getSku())) {
            throw new DuplicateResourceException("Product with SKU '" + request.getSku() + "' already exists");
        }

        if (hasBarcode(request.getBarcode()) && productRepository.existsByBarcode(request.getBarcode())) {
            throw new DuplicateResourceException("Product with barcode '" + request.getBarcode() + "' already exists");
        }

        validateUnitRules(request.getSku(), request.getUnitOfMeasure(),
                request.getStockQuantity(), request.getMinimumStockLevel());

        Category category = resolveCategory(request.getCategoryId());

        Product product = productMapper.toEntity(request);
        product.setCategory(category);
        product.setIsActive(true);

        Product saved = productRepository.save(product);
        log.info("Product created with id={}, sku={}", saved.getId(), saved.getSku());
        return productMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return productRepository.findById(id)
                .map(productMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse findByBarcode(String barcode) {
        return productRepository.findByBarcode(barcode)
                .map(productMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with barcode: " + barcode));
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
                .orElseThrow(() -> new ResourceNotFoundException("No product matches scanned code: " + code));
        Product product = productRepository.findBySku(label.itemCode())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No product with SKU " + label.itemCode() + " for scale label " + code));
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
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        if (productRepository.existsBySkuAndIdNot(request.getSku(), id)) {
            throw new DuplicateResourceException("Product with SKU '" + request.getSku() + "' already exists");
        }

        if (hasBarcode(request.getBarcode()) && productRepository.existsByBarcodeAndIdNot(request.getBarcode(), id)) {
            throw new DuplicateResourceException("Product with barcode '" + request.getBarcode() + "' already exists");
        }

        validateUnitRules(request.getSku(), request.getUnitOfMeasure(),
                request.getStockQuantity(), request.getMinimumStockLevel());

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
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        product.setIsActive(false);
        productRepository.save(product);
        log.info("Product deactivated with id={}", id);
    }

    private Specification<Product> buildSpec(String search, Long categoryId, Boolean activeOnly) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("sku")), pattern)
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

    /**
     * Weighed products are identified on scale labels by their SKU, so it must fit the label's item code.
     * Products counted in whole units cannot hold fractional stock.
     */
    private void validateUnitRules(String sku, UnitOfMeasure unit, BigDecimal stock, BigDecimal minimumStock) {
        if (unit.isFractional() && !scaleBarcodeProperties.isValidItemCode(sku)) {
            throw new BusinessValidationException("SKU of a product sold by " + unit + " must be exactly "
                    + scaleBarcodeProperties.itemCodeLength() + " digits, to match scale labels");
        }
        if (!unit.accepts(stock) || !unit.accepts(minimumStock)) {
            throw new BusinessValidationException(
                    "Stock quantity and minimum stock level of a product sold by " + unit + " must be whole numbers");
        }
    }

    private Category resolveCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));
    }

    private boolean hasBarcode(String barcode) {
        return barcode != null && !barcode.isBlank();
    }
}
