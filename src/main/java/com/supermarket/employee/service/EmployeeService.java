package com.supermarket.employee.service;

import com.supermarket.employee.dto.request.ChangePasswordRequest;
import com.supermarket.employee.dto.request.CreateEmployeeRequest;
import com.supermarket.employee.dto.request.UpdateEmployeeRequest;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.employee.dto.response.EmployeeResponse;
import org.springframework.data.domain.Pageable;

public interface EmployeeService {

    EmployeeResponse create(CreateEmployeeRequest request);

    EmployeeResponse findById(Long id);

    EmployeeResponse findByUsername(String username);

    PagedResponse<EmployeeResponse> findAll(Pageable pageable);

    EmployeeResponse update(Long id, UpdateEmployeeRequest request);

    void changePassword(Long id, ChangePasswordRequest request);

    void delete(Long id);
}
