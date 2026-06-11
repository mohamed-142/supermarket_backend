package com.supermarket.customer.repository;

import com.supermarket.customer.entity.CustomerLedger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerLedgerRepository extends JpaRepository<CustomerLedger, Long> {

    Page<CustomerLedger> findByCustomerIdOrderByCreatedAtDesc(Long customerId, Pageable pageable);

    Optional<CustomerLedger> findByIdAndCustomerId(Long id, Long customerId);
}
