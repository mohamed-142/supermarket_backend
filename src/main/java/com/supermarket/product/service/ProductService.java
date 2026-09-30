package com.supermarket.product.service;

import com.supermarket.common.response.PagedResponse;
import com.supermarket.product.dto.request.CreateProductRequest;
import com.supermarket.product.dto.request.UpdateProductRequest;
import com.supermarket.product.dto.response.ProductResponse;
import com.supermarket.product.dto.response.ProductScanResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ProductService {

    /** The starting stock is recorded as received by {@code currentUsername}. */
    ProductResponse create(CreateProductRequest request, String currentUsername);

    ProductResponse findById(Long id);

    ProductResponse findByBarcode(String barcode);

    /** Resolves a code scanned at the till: a product barcode, or a scale label carrying the quantity. */
    ProductScanResponse scan(String code);

    PagedResponse<ProductResponse> findAll(String search, Long categoryId, Boolean activeOnly, Pageable pageable);

    List<ProductResponse> findLowStock();

    ProductResponse update(Long id, UpdateProductRequest request);

    void delete(Long id);
}
