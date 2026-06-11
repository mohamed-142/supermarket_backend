package com.supermarket.customer.service.impl;

import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.customer.dto.request.CreateCustomerRequest;
import com.supermarket.customer.dto.request.UpdateCustomerRequest;
import com.supermarket.customer.dto.response.CustomerResponse;
import com.supermarket.customer.entity.Customer;
import com.supermarket.customer.mapper.CustomerMapper;
import com.supermarket.customer.repository.CustomerRepository;
import com.supermarket.customer.service.CustomerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;

    @Override
    @Transactional
    public CustomerResponse create(CreateCustomerRequest request) {
        if (customerRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("Customer with phone '" + request.getPhone() + "' already exists");
        }

        Customer customer = customerMapper.toEntity(request);
        customer.setCustomerCode(generateUniqueCustomerCode());
        Customer saved = customerRepository.save(customer);
        log.info("Customer created with id={}, code={}", saved.getId(), saved.getCustomerCode());
        return customerMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse findById(Long id) {
        return customerRepository.findById(id)
                .map(customerMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerResponse> findAll() {
        return customerRepository.findAll().stream()
                .map(customerMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerResponse> findAllActive() {
        return customerRepository.findAllByIsActive(Boolean.TRUE).stream()
                .map(customerMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CustomerResponse update(Long id, UpdateCustomerRequest request) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));

        if (customerRepository.existsByPhoneAndIdNot(request.getPhone(), id)) {
            throw new DuplicateResourceException("Customer with phone '" + request.getPhone() + "' already exists");
        }

        customerMapper.updateEntity(request, customer);
        log.info("Customer updated with id={}", id);
        return customerMapper.toResponse(customerRepository.save(customer));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!customerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Customer not found with id: " + id);
        }
        customerRepository.deleteById(id);
        log.info("Customer deleted with id={}", id);
    }

    private String generateUniqueCustomerCode() {
        String code;
        do {
            code = "CUST-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        } while (customerRepository.existsByCustomerCode(code));
        return code;
    }
}
