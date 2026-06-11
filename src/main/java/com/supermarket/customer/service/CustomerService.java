package com.supermarket.customer.service;

import com.supermarket.common.response.PagedResponse;
import com.supermarket.customer.dto.request.CreateCustomerRequest;
import com.supermarket.customer.dto.request.UpdateCustomerRequest;
import com.supermarket.customer.dto.response.CustomerResponse;
import org.springframework.data.domain.Pageable;

public interface CustomerService {

    CustomerResponse create(CreateCustomerRequest request);

    CustomerResponse findById(Long id);

    PagedResponse<CustomerResponse> findAll(String search, Boolean activeOnly, Pageable pageable);

    CustomerResponse update(Long id, UpdateCustomerRequest request);

    void delete(Long id);
}
