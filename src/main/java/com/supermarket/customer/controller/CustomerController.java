package com.supermarket.customer.controller;

import com.supermarket.common.response.ApiResponse;
import com.supermarket.customer.dto.request.CreateCustomerRequest;
import com.supermarket.customer.dto.request.UpdateCustomerRequest;
import com.supermarket.customer.dto.response.CustomerResponse;
import com.supermarket.customer.service.CustomerService;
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

@Tag(name = "Customers", description = "Customer management")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @Operation(summary = "Create a new customer")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('CASHIER')")
    public ResponseEntity<ApiResponse<CustomerResponse>> create(
            @Valid @RequestBody CreateCustomerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Customer created successfully", customerService.create(request)));
    }

    @Operation(summary = "Get a customer by ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerResponse>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(customerService.findById(id)));
    }

    @Operation(summary = "Get all customers")
    @GetMapping
    public ResponseEntity<ApiResponse<List<CustomerResponse>>> findAll(
            @RequestParam(required = false) Boolean activeOnly) {
        List<CustomerResponse> result = Boolean.TRUE.equals(activeOnly)
                ? customerService.findAllActive()
                : customerService.findAll();
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @Operation(summary = "Update a customer")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('CASHIER')")
    public ResponseEntity<ApiResponse<CustomerResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCustomerRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success("Customer updated successfully", customerService.update(id, request)));
    }

    @Operation(summary = "Delete a customer")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        customerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
