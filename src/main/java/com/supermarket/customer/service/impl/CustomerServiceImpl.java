package com.supermarket.customer.service.impl;

import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.customer.dto.request.CreateCustomerRequest;
import com.supermarket.customer.dto.request.UpdateCustomerRequest;
import com.supermarket.customer.dto.response.CustomerResponse;
import com.supermarket.customer.entity.Customer;
import com.supermarket.customer.mapper.CustomerMapper;
import com.supermarket.customer.repository.CustomerRepository;
import com.supermarket.customer.service.CustomerService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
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
            throw new DuplicateResourceException(ErrorMessage.CUSTOMER_PHONE_TAKEN, request.getPhone());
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
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.CUSTOMER_NOT_FOUND, id));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<CustomerResponse> findAll(String search, Boolean activeOnly, Pageable pageable) {
        Specification<Customer> spec = buildSpec(search, activeOnly);
        Page<CustomerResponse> page = customerRepository.findAll(spec, pageable).map(customerMapper::toResponse);
        return PagedResponse.of(page);
    }

    @Override
    @Transactional
    public CustomerResponse update(Long id, UpdateCustomerRequest request) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.CUSTOMER_NOT_FOUND, id));

        if (customerRepository.existsByPhoneAndIdNot(request.getPhone(), id)) {
            throw new DuplicateResourceException(ErrorMessage.CUSTOMER_PHONE_TAKEN, request.getPhone());
        }

        customerMapper.updateEntity(request, customer);
        log.info("Customer updated with id={}", id);
        return customerMapper.toResponse(customerRepository.save(customer));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!customerRepository.existsById(id)) {
            throw new ResourceNotFoundException(ErrorMessage.CUSTOMER_NOT_FOUND, id);
        }
        customerRepository.deleteById(id);
        log.info("Customer deleted with id={}", id);
    }

    private Specification<Customer> buildSpec(String search, Boolean activeOnly) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("phone")), pattern),
                        cb.like(cb.lower(root.get("customerCode")), pattern)
                ));
            }
            if (activeOnly != null) {
                predicates.add(activeOnly
                        ? cb.isTrue(root.get("isActive"))
                        : cb.isFalse(root.get("isActive")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private String generateUniqueCustomerCode() {
        String code;
        do {
            code = "CUST-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        } while (customerRepository.existsByCustomerCode(code));
        return code;
    }
}
