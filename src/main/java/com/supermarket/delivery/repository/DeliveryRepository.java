package com.supermarket.delivery.repository;

import com.supermarket.delivery.entity.Delivery;
import com.supermarket.supplier.entity.Supplier;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long>, JpaSpecificationExecutor<Delivery> {

    /** Locked so a delivery is cancelled once, even when two admins cancel it at the same moment. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Delivery d WHERE d.id = :id")
    Optional<Delivery> findByIdForUpdate(@Param("id") Long id);

    /**
     * Holds the delivery-number lock until the transaction ends, so two deliveries saved at the same moment
     * never get the same number.
     */
    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(:key)", nativeQuery = true)
    Integer lockNumbering(@Param("key") long key);

    /** The highest number starting with {@code prefix} (numbers are zero-padded, so text order is number order). */
    @Query("SELECT MAX(d.deliveryNumber) FROM Delivery d WHERE d.deliveryNumber LIKE CONCAT(:prefix, '%')")
    String findLastNumber(@Param("prefix") String prefix);

    /** Real, active suppliers that delivered the product, most recent first (cancelled deliveries do not count). */
    @Query("""
            SELECT d.supplier FROM StockMovement m JOIN m.delivery d
            WHERE m.product.id = :productId
              AND m.type = com.supermarket.stock.entity.StockMovementType.RECEIVE
              AND d.status = com.supermarket.delivery.entity.DeliveryStatus.RECEIVED
              AND d.supplier.isPlaceholder = false
              AND d.supplier.isActive = true
            ORDER BY m.createdAt DESC, m.id DESC
            """)
    List<Supplier> findSuppliersOfProduct(@Param("productId") Long productId, Pageable pageable);
}
