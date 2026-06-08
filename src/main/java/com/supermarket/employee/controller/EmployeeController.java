package com.supermarket.employee.controller;

import com.supermarket.common.response.ApiResponse;
import com.supermarket.employee.dto.request.ChangePasswordRequest;
import com.supermarket.employee.dto.request.CreateEmployeeRequest;
import com.supermarket.employee.dto.request.UpdateEmployeeRequest;
import com.supermarket.employee.dto.response.EmployeeResponse;
import com.supermarket.employee.service.EmployeeService;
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

@Tag(name = "Employees", description = "Employee management")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @Operation(summary = "Get current authenticated employee profile")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<EmployeeResponse>> getCurrentEmployee(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                employeeService.findByUsername(authentication.getName())));
    }

    @Operation(summary = "Get all employees")
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<EmployeeResponse>>> findAll() {
        return ResponseEntity.ok(ApiResponse.success(employeeService.findAll()));
    }

    @Operation(summary = "Get an employee by ID")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.findById(id)));
    }

    @Operation(summary = "Create a new employee")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> create(
            @Valid @RequestBody CreateEmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Employee created successfully", employeeService.create(request)));
    }

    @Operation(summary = "Update an employee")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EmployeeResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEmployeeRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success("Employee updated successfully", employeeService.update(id, request)));
    }

    @Operation(summary = "Reset an employee password")
    @PatchMapping("/{id}/password")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @PathVariable Long id,
            @Valid @RequestBody ChangePasswordRequest request) {
        employeeService.changePassword(id, request);
        return ResponseEntity.ok(ApiResponse.success("Password updated successfully"));
    }

    @Operation(summary = "Delete an employee")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        employeeService.delete(id);
        return ResponseEntity.ok(ApiResponse.success("Employee deleted successfully"));
    }
}
