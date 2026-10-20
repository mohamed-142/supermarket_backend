package com.supermarket.supplier.repository;

import com.supermarket.supplier.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface SupplierRepository extends JpaRepository<Supplier, Long>, JpaSpecificationExecutor<Supplier> {

    Optional<Supplier> findByMobile(String mobile);

    Optional<Supplier> findByMobileAndIdNot(String mobile, Long id);
}
