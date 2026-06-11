package com.supermarket.customer.service;

import com.supermarket.customer.dto.request.CreateCustomerAddressRequest;
import com.supermarket.customer.dto.request.UpdateCustomerAddressRequest;
import com.supermarket.customer.dto.response.CustomerAddressResponse;

import java.util.List;

public interface CustomerAddressService {

    CustomerAddressResponse create(Long customerId, CreateCustomerAddressRequest request);

    CustomerAddressResponse findById(Long customerId, Long addressId);

    List<CustomerAddressResponse> findAllByCustomer(Long customerId);

    CustomerAddressResponse update(Long customerId, Long addressId, UpdateCustomerAddressRequest request);

    void delete(Long customerId, Long addressId);
}
