package com.supermarket.employee.service.impl;

import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.employee.dto.request.ChangePasswordRequest;
import com.supermarket.employee.dto.request.CreateEmployeeRequest;
import com.supermarket.employee.dto.request.UpdateEmployeeRequest;
import com.supermarket.employee.dto.response.EmployeeResponse;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.mapper.EmployeeMapper;
import com.supermarket.employee.repository.EmployeeRepository;
import com.supermarket.employee.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeMapper employeeMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public EmployeeResponse create(CreateEmployeeRequest request) {
        if (employeeRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException(ErrorMessage.EMPLOYEE_USERNAME_TAKEN, request.getUsername());
        }
        Employee employee = employeeMapper.toEntity(request);
        employee.setPasswordHash(passwordEncoder.encode(request.getPassword()));

        Employee saved = employeeRepository.save(employee);
        log.info("Employee created with id={}, username={}", saved.getId(), saved.getUsername());
        return employeeMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse findById(Long id) {
        return employeeRepository.findById(id)
                .map(employeeMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.EMPLOYEE_NOT_FOUND, id));
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse findByUsername(String username) {
        return employeeRepository.findByUsername(username)
                .map(employeeMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.EMPLOYEE_USERNAME_NOT_FOUND, username));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<EmployeeResponse> findAll(Pageable pageable) {
        return PagedResponse.of(employeeRepository.findAll(pageable).map(employeeMapper::toResponse));
    }

    @Override
    @Transactional
    public EmployeeResponse update(Long id, UpdateEmployeeRequest request) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.EMPLOYEE_NOT_FOUND, id));

        employeeMapper.updateEntity(request, employee);
        log.info("Employee updated with id={}", id);
        return employeeMapper.toResponse(employeeRepository.save(employee));
    }

    @Override
    @Transactional
    public void changePassword(Long id, ChangePasswordRequest request) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.EMPLOYEE_NOT_FOUND, id));

        employee.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        employeeRepository.save(employee);
        log.info("Password changed for employee id={}", id);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!employeeRepository.existsById(id)) {
            throw new ResourceNotFoundException(ErrorMessage.EMPLOYEE_NOT_FOUND, id);
        }
        employeeRepository.deleteById(id);
        log.info("Employee deleted with id={}", id);
    }
}
