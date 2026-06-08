package com.supermarket.product.service;

import com.supermarket.product.dto.request.CreateProductRequest;
import com.supermarket.product.dto.request.UpdateProductRequest;
import com.supermarket.product.dto.response.ProductResponse;

import java.util.List;

public interface ProductService {

    ProductResponse create(CreateProductRequest request);

    ProductResponse findById(Long id);

    ProductResponse findByBarcode(String barcode);

    List<ProductResponse> findAll();

    List<ProductResponse> findByCategory(Long categoryId);

    List<ProductResponse> findLowStock();

    ProductResponse update(Long id, UpdateProductRequest request);

    void delete(Long id);
}
