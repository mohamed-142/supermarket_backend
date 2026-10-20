package com.supermarket.supplier.service;

import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.storage.StoredFile;
import com.supermarket.supplier.dto.request.CreateSupplierRequest;
import com.supermarket.supplier.dto.request.UpdateSupplierRequest;
import com.supermarket.supplier.dto.response.SupplierResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface SupplierService {

    SupplierResponse create(CreateSupplierRequest request);

    SupplierResponse findById(Long id);

    /** Searches Arabic name (ignoring hamza and similar spellings), English name, company and mobile. */
    PagedResponse<SupplierResponse> findAll(String search, Boolean activeOnly, Pageable pageable);

    SupplierResponse update(Long id, UpdateSupplierRequest request);

    /** Suppliers are deactivated, never deleted, so past deliveries keep them. */
    void deactivate(Long id);

    /** Sets or replaces the supplier's photo: JPEG, PNG or WebP up to 2 MB. */
    SupplierResponse uploadImage(Long id, MultipartFile file);

    StoredFile image(Long id);

    void removeImage(Long id);
}
