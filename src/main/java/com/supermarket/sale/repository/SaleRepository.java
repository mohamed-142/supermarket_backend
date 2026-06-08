package com.supermarket.sale.repository;

import com.supermarket.sale.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SaleRepository extends JpaRepository<Sale, Long> {

    Optional<Sale> findByReceiptNumber(String receiptNumber);

    List<Sale> findByEmployeeId(Long employeeId);

    List<Sale> findBySessionId(Long sessionId);

    List<Sale> findByCreatedAtBetween(LocalDateTime from, LocalDateTime to);

    List<Sale> findByEmployeeIdAndCreatedAtBetween(Long employeeId, LocalDateTime from, LocalDateTime to);
}
