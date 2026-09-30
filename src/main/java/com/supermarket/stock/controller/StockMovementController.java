package com.supermarket.stock.controller;

import com.supermarket.common.response.ApiResponse;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.stock.dto.request.AdjustStockRequest;
import com.supermarket.stock.dto.request.ReceiveStockRequest;
import com.supermarket.stock.dto.response.StockMovementResponse;
import com.supermarket.stock.entity.StockMovementType;
import com.supermarket.stock.service.StockMovementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "Stock movements", description = "Goods received, stock adjustments and stock history")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/stock-movements")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class StockMovementController {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final StockMovementService movementService;

    @Operation(summary = "Record goods received; a unit cost becomes the product's cost price")
    @PostMapping("/receive")
    public ResponseEntity<ApiResponse<StockMovementResponse>> receive(
            @Valid @RequestBody ReceiveStockRequest request, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Stock received", movementService.receive(request, authentication.getName())));
    }

    @Operation(summary = "Adjust stock by hand: count difference, damage or expiry, with a reason")
    @PostMapping("/adjust")
    public ResponseEntity<ApiResponse<StockMovementResponse>> adjust(
            @Valid @RequestBody AdjustStockRequest request, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Stock adjusted", movementService.adjust(request, authentication.getName())));
    }

    @Operation(summary = "Stock history, newest first (paginated)")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<StockMovementResponse>>> findAll(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) StockMovementType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        PageRequest pageable = PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE), NEWEST_FIRST);
        return ResponseEntity.ok(ApiResponse.success(movementService.findAll(productId, type, from, to, pageable)));
    }
}
