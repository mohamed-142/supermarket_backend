package com.supermarket.cashier.controller;

import com.supermarket.cashier.dto.request.CloseSessionRequest;
import com.supermarket.cashier.dto.request.OpenSessionRequest;
import com.supermarket.cashier.dto.response.CashierSessionResponse;
import com.supermarket.cashier.service.CashierSessionService;
import com.supermarket.common.response.ApiResponse;
import com.supermarket.common.response.PagedResponse;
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
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Cashier Sessions", description = "Cashier session management")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class CashierSessionController {

    private final CashierSessionService sessionService;

    @Operation(summary = "Open a new cashier session")
    @PostMapping("/open")
    public ResponseEntity<ApiResponse<CashierSessionResponse>> openSession(
            @Valid @RequestBody OpenSessionRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Session opened successfully",
                        sessionService.openSession(authentication.getName(), request)));
    }

    @Operation(summary = "Close a cashier session",
            description = "Cashiers may close only their own session; admins may close any session")
    @PostMapping("/{id}/close")
    public ResponseEntity<ApiResponse<CashierSessionResponse>> closeSession(
            @PathVariable Long id,
            @Valid @RequestBody CloseSessionRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success("Session closed successfully",
                sessionService.closeSession(id, authentication.getName(), request)));
    }

    @Operation(summary = "Get current active session for authenticated employee")
    @GetMapping("/active")
    public ResponseEntity<ApiResponse<CashierSessionResponse>> getActiveSession(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                sessionService.findActiveSession(authentication.getName())));
    }

    @Operation(summary = "Get a session by ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CashierSessionResponse>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(sessionService.findById(id)));
    }

    @Operation(summary = "Get all sessions (paginated)")
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<CashierSessionResponse>>> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(defaultValue = "openedAt,desc") String sort) {
        return ResponseEntity.ok(ApiResponse.success(
                sessionService.findAll(buildPageable(page, size, sort))));
    }

    @Operation(summary = "Get sessions for a specific employee (paginated)")
    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PagedResponse<CashierSessionResponse>>> findByEmployee(
            @PathVariable Long employeeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(defaultValue = "openedAt,desc") String sort) {
        return ResponseEntity.ok(ApiResponse.success(
                sessionService.findByEmployee(employeeId, buildPageable(page, size, sort))));
    }

    private Pageable buildPageable(int page, int size, String sort) {
        size = Math.min(size, 100);
        String[] parts = sort.split(",");
        Sort.Direction direction = parts.length > 1 && parts[1].equalsIgnoreCase("desc")
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return PageRequest.of(page, size, Sort.by(direction, parts[0]));
    }
}
