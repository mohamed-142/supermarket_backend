package com.supermarket.customer.service;

import com.supermarket.common.response.PagedResponse;
import com.supermarket.customer.dto.request.CreateLedgerEntryRequest;
import com.supermarket.customer.dto.response.CustomerLedgerResponse;
import org.springframework.data.domain.Pageable;

public interface CustomerLedgerService {

    CustomerLedgerResponse recordManualTransaction(Long customerId, CreateLedgerEntryRequest request, Long employeeId);

    CustomerLedgerResponse findById(Long customerId, Long ledgerId);

    PagedResponse<CustomerLedgerResponse> findByCustomerId(Long customerId, Pageable pageable);
}
