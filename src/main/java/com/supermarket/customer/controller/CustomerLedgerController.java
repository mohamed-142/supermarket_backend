package com.supermarket.customer.controller;

import com.supermarket.common.response.ApiResponse;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.security.EmployeeDetails;
import com.supermarket.customer.dto.request.CreateLedgerEntryRequest;
import com.supermarket.customer.dto.response.CustomerLedgerResponse;
import com.supermarket.customer.service.CustomerLedgerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Customer Ledger", description = "Customer account ledger management")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/customers/{customerId}/ledger")
@RequiredArgsConstructor
public class CustomerLedgerController {

    private final CustomerLedgerService ledgerService;

    @Operation(summary = "Record a manual ledger transaction for a customer")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('CASHIER')")
    public ResponseEntity<ApiResponse<CustomerLedgerResponse>> recordTransaction(
            @PathVariable Long customerId,
            @Valid @RequestBody CreateLedgerEntryRequest request,
            @AuthenticationPrincipal EmployeeDetails employeeDetails) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Ledger entry recorded successfully",
                        ledgerService.recordManualTransaction(customerId, request, employeeDetails.getId())));
    }

    @Operation(summary = "Get ledger history for a customer (paginated)")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<CustomerLedgerResponse>>> findByCustomer(
            @PathVariable Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(ApiResponse.success(
                ledgerService.findByCustomerId(customerId, pageable)));
    }

    @Operation(summary = "Get a specific ledger entry for a customer")
    @GetMapping("/{ledgerId}")
    public ResponseEntity<ApiResponse<CustomerLedgerResponse>> findById(
            @PathVariable Long customerId,
            @PathVariable Long ledgerId) {
        return ResponseEntity.ok(ApiResponse.success(
                ledgerService.findById(customerId, ledgerId)));
    }
}
