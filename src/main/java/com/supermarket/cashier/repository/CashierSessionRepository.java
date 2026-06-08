package com.supermarket.cashier.repository;

import com.supermarket.cashier.entity.CashierSession;
import com.supermarket.cashier.entity.SessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CashierSessionRepository extends JpaRepository<CashierSession, Long> {

    Optional<CashierSession> findByEmployeeIdAndStatus(Long employeeId, SessionStatus status);

    boolean existsByEmployeeIdAndStatus(Long employeeId, SessionStatus status);

    List<CashierSession> findByEmployeeId(Long employeeId);

    List<CashierSession> findByStatus(SessionStatus status);
}
