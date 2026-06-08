package com.supermarket.sale.repository;

import com.supermarket.sale.entity.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {

    List<SaleItem> findByProductId(Long productId);

    List<SaleItem> findBySale_CreatedAtBetween(LocalDateTime from, LocalDateTime to);
}
