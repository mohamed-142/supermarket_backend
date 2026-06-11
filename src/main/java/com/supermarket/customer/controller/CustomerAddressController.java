package com.supermarket.customer.controller;

import com.supermarket.common.response.ApiResponse;
import com.supermarket.customer.dto.request.CreateCustomerAddressRequest;
import com.supermarket.customer.dto.request.UpdateCustomerAddressRequest;
import com.supermarket.customer.dto.response.CustomerAddressResponse;
import com.supermarket.customer.service.CustomerAddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Customer Addresses", description = "Customer address management")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/customers/{customerId}/addresses")
@RequiredArgsConstructor
public class CustomerAddressController {

    private final CustomerAddressService addressService;

    @Operation(summary = "Add an address to a customer")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('CASHIER')")
    public ResponseEntity<ApiResponse<CustomerAddressResponse>> create(
            @PathVariable Long customerId,
            @Valid @RequestBody CreateCustomerAddressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Address created successfully",
                        addressService.create(customerId, request)));
    }

    @Operation(summary = "Get an address by ID")
    @GetMapping("/{addressId}")
    public ResponseEntity<ApiResponse<CustomerAddressResponse>> findById(
            @PathVariable Long customerId,
            @PathVariable Long addressId) {
        return ResponseEntity.ok(ApiResponse.success(addressService.findById(customerId, addressId)));
    }

    @Operation(summary = "Get all addresses for a customer")
    @GetMapping
    public ResponseEntity<ApiResponse<List<CustomerAddressResponse>>> findAll(
            @PathVariable Long customerId) {
        return ResponseEntity.ok(ApiResponse.success(addressService.findAllByCustomer(customerId)));
    }

    @Operation(summary = "Update a customer address")
    @PutMapping("/{addressId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CASHIER')")
    public ResponseEntity<ApiResponse<CustomerAddressResponse>> update(
            @PathVariable Long customerId,
            @PathVariable Long addressId,
            @Valid @RequestBody UpdateCustomerAddressRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Address updated successfully",
                addressService.update(customerId, addressId, request)));
    }

    @Operation(summary = "Delete a customer address")
    @DeleteMapping("/{addressId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable Long customerId,
            @PathVariable Long addressId) {
        addressService.delete(customerId, addressId);
        return ResponseEntity.noContent().build();
    }
}
