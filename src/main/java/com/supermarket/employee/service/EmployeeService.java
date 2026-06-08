package com.supermarket.employee.service;

import com.supermarket.employee.dto.request.ChangePasswordRequest;
import com.supermarket.employee.dto.request.CreateEmployeeRequest;
import com.supermarket.employee.dto.request.UpdateEmployeeRequest;
import com.supermarket.employee.dto.response.EmployeeResponse;

import java.util.List;

public interface EmployeeService {

    EmployeeResponse create(CreateEmployeeRequest request);

    EmployeeResponse findById(Long id);

    EmployeeResponse findByUsername(String username);

    List<EmployeeResponse> findAll();

    EmployeeResponse update(Long id, UpdateEmployeeRequest request);

    void changePassword(Long id, ChangePasswordRequest request);

    void delete(Long id);
}
