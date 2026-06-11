package com.supermarket.customer.service;

import com.supermarket.customer.dto.request.CreateCustomerRequest;
import com.supermarket.customer.dto.request.UpdateCustomerRequest;
import com.supermarket.customer.dto.response.CustomerResponse;

import java.util.List;

public interface CustomerService {

    CustomerResponse create(CreateCustomerRequest request);

    CustomerResponse findById(Long id);

    List<CustomerResponse> findAll();

    List<CustomerResponse> findAllActive();

    CustomerResponse update(Long id, UpdateCustomerRequest request);

    void delete(Long id);
}
