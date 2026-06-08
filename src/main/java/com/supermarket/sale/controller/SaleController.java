package com.supermarket.sale.controller;

import com.supermarket.common.response.ApiResponse;
import com.supermarket.sale.dto.request.CreateSaleRequest;
import com.supermarket.sale.dto.response.SaleResponse;
import com.supermarket.sale.service.SaleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Sales", description = "POS sales processing")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/sales")
@RequiredArgsConstructor
public class SaleController {

    private final SaleService saleService;

    @Operation(summary = "Create a new sale (requires an open cashier session)")
    @PostMapping
    public ResponseEntity<ApiResponse<SaleResponse>> create(
            @Valid @RequestBody CreateSaleRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Sale created successfully",
                        saleService.create(request, authentication.getName())));
    }

    @Operation(summary = "Get a sale by ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SaleResponse>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(saleService.findById(id)));
    }

    @Operation(summary = "Get a sale by receipt number")
    @GetMapping("/receipt/{receiptNumber}")
    public ResponseEntity<ApiResponse<SaleResponse>> findByReceiptNumber(@PathVariable String receiptNumber) {
        return ResponseEntity.ok(ApiResponse.success(saleService.findByReceiptNumber(receiptNumber)));
    }

    @Operation(summary = "Get all sales")
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<SaleResponse>>> findAll() {
        return ResponseEntity.ok(ApiResponse.success(saleService.findAll()));
    }

    @Operation(summary = "Get sales for a specific session")
    @GetMapping("/session/{sessionId}")
    public ResponseEntity<ApiResponse<List<SaleResponse>>> findBySession(@PathVariable Long sessionId) {
        return ResponseEntity.ok(ApiResponse.success(saleService.findBySession(sessionId)));
    }

    @Operation(summary = "Get sales for a specific employee")
    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<SaleResponse>>> findByEmployee(@PathVariable Long employeeId) {
        return ResponseEntity.ok(ApiResponse.success(saleService.findByEmployee(employeeId)));
    }
}
