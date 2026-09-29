package com.supermarket.cashier.repository;

import com.supermarket.cashier.entity.CashierSession;
import com.supermarket.cashier.entity.SessionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CashierSessionRepository extends JpaRepository<CashierSession, Long> {

    Optional<CashierSession> findByEmployeeIdAndStatus(Long employeeId, SessionStatus status);

    boolean existsByEmployeeIdAndStatus(Long employeeId, SessionStatus status);

    Page<CashierSession> findByEmployeeId(Long employeeId, Pageable pageable);

    List<CashierSession> findByStatus(SessionStatus status);

    /** Locks the session row so a sale and a session close cannot interleave. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM CashierSession s WHERE s.id = :id")
    Optional<CashierSession> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM CashierSession s WHERE s.employee.id = :employeeId AND s.status = :status")
    Optional<CashierSession> findByEmployeeIdAndStatusForUpdate(@Param("employeeId") Long employeeId,
                                                               @Param("status") SessionStatus status);
}
