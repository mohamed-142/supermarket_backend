package com.supermarket.supplier.controller;

import com.supermarket.common.response.ApiResponse;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.storage.StoredFile;
import com.supermarket.supplier.dto.request.CreateSupplierRequest;
import com.supermarket.supplier.dto.request.UpdateSupplierRequest;
import com.supermarket.supplier.dto.response.SupplierResponse;
import com.supermarket.supplier.service.SupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Suppliers", description = "Who goods are received from")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/suppliers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class SupplierController {

    private static final int MAX_PAGE_SIZE = 100;

    private final SupplierService supplierService;

    @Operation(summary = "Add a supplier")
    @PostMapping
    public ResponseEntity<ApiResponse<SupplierResponse>> create(@Valid @RequestBody CreateSupplierRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Supplier created successfully", supplierService.create(request)));
    }

    @Operation(summary = "Get a supplier by ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SupplierResponse>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(supplierService.findById(id)));
    }

    @Operation(summary = "Search suppliers by name, company or mobile (paginated)")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<SupplierResponse>>> findAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean activeOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(defaultValue = "nameAr,asc") String sort) {
        String[] parts = sort.split(",");
        Sort.Direction direction = parts.length > 1 && parts[1].equalsIgnoreCase("desc")
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        PageRequest pageable = PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE), Sort.by(direction, parts[0]));
        return ResponseEntity.ok(ApiResponse.success(supplierService.findAll(search, activeOnly, pageable)));
    }

    @Operation(summary = "Update a supplier")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<SupplierResponse>> update(
            @PathVariable Long id, @Valid @RequestBody UpdateSupplierRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success("Supplier updated successfully", supplierService.update(id, request)));
    }

    @Operation(summary = "Deactivate a supplier")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        supplierService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Set or replace the supplier's photo (JPEG, PNG or WebP, up to 2 MB)")
    @PutMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<SupplierResponse>> uploadImage(
            @PathVariable Long id, @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success("Supplier photo saved", supplierService.uploadImage(id, file)));
    }

    @Operation(summary = "The supplier's photo")
    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> image(@PathVariable Long id) {
        StoredFile image = supplierService.image(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.noStore())
                .body(image.content());
    }

    @Operation(summary = "Remove the supplier's photo")
    @DeleteMapping("/{id}/image")
    public ResponseEntity<Void> removeImage(@PathVariable Long id) {
        supplierService.removeImage(id);
        return ResponseEntity.noContent().build();
    }
}
