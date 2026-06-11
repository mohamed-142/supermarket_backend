package com.supermarket.customer.service.impl;

import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.customer.dto.request.CreateCustomerAddressRequest;
import com.supermarket.customer.dto.request.UpdateCustomerAddressRequest;
import com.supermarket.customer.dto.response.CustomerAddressResponse;
import com.supermarket.customer.entity.Customer;
import com.supermarket.customer.entity.CustomerAddress;
import com.supermarket.customer.mapper.CustomerAddressMapper;
import com.supermarket.customer.repository.CustomerAddressRepository;
import com.supermarket.customer.repository.CustomerRepository;
import com.supermarket.customer.service.CustomerAddressService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerAddressServiceImpl implements CustomerAddressService {

    private final CustomerAddressRepository addressRepository;
    private final CustomerRepository customerRepository;
    private final CustomerAddressMapper addressMapper;

    @Override
    @Transactional
    public CustomerAddressResponse create(Long customerId, CreateCustomerAddressRequest request) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + customerId));

        if (Boolean.TRUE.equals(request.getIsDefault())) {
            addressRepository.clearDefaultForCustomer(customerId);
        }

        CustomerAddress address = addressMapper.toEntity(request);
        address.setCustomer(customer);
        CustomerAddress saved = addressRepository.save(address);
        log.info("Address created with id={} for customerId={}", saved.getId(), customerId);
        return addressMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerAddressResponse findById(Long customerId, Long addressId) {
        ensureCustomerExists(customerId);
        return addressRepository.findByIdAndCustomerId(addressId, customerId)
                .map(addressMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Address not found with id: " + addressId + " for customer: " + customerId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerAddressResponse> findAllByCustomer(Long customerId) {
        ensureCustomerExists(customerId);
        return addressRepository.findAllByCustomerId(customerId).stream()
                .map(addressMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CustomerAddressResponse update(Long customerId, Long addressId, UpdateCustomerAddressRequest request) {
        ensureCustomerExists(customerId);
        CustomerAddress address = addressRepository.findByIdAndCustomerId(addressId, customerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Address not found with id: " + addressId + " for customer: " + customerId));

        if (Boolean.TRUE.equals(request.getIsDefault())) {
            addressRepository.clearDefaultForCustomer(customerId);
        }

        addressMapper.updateEntity(request, address);
        log.info("Address updated with id={} for customerId={}", addressId, customerId);
        return addressMapper.toResponse(addressRepository.save(address));
    }

    @Override
    @Transactional
    public void delete(Long customerId, Long addressId) {
        ensureCustomerExists(customerId);
        if (!addressRepository.existsByIdAndCustomerId(addressId, customerId)) {
            throw new ResourceNotFoundException(
                    "Address not found with id: " + addressId + " for customer: " + customerId);
        }
        addressRepository.deleteById(addressId);
        log.info("Address deleted with id={} for customerId={}", addressId, customerId);
    }

    private void ensureCustomerExists(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer not found with id: " + customerId);
        }
    }
}
