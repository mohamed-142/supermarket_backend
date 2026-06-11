package com.supermarket.cashier.repository;

import com.supermarket.cashier.entity.CashierSession;
import com.supermarket.cashier.entity.SessionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CashierSessionRepository extends JpaRepository<CashierSession, Long> {

    Optional<CashierSession> findByEmployeeIdAndStatus(Long employeeId, SessionStatus status);

    boolean existsByEmployeeIdAndStatus(Long employeeId, SessionStatus status);

    Page<CashierSession> findByEmployeeId(Long employeeId, Pageable pageable);

    List<CashierSession> findByStatus(SessionStatus status);
}
