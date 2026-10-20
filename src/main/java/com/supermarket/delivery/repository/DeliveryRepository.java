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

import java.time.LocalDateTime;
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

    /** Spending per supplier on deliveries received in [from, to), biggest first. */
    @Query("""
            SELECT s.id AS supplierId, s.nameAr AS nameAr, s.nameEn AS nameEn, s.isPlaceholder AS isPlaceholder,
                   COUNT(d) AS deliveryCount, SUM(d.totalCost) AS totalCost
            FROM Delivery d JOIN d.supplier s
            WHERE d.status = com.supermarket.delivery.entity.DeliveryStatus.RECEIVED
              AND d.createdAt >= :from AND d.createdAt < :to
            GROUP BY s.id, s.nameAr, s.nameEn, s.isPlaceholder
            ORDER BY SUM(d.totalCost) DESC, s.id
            """)
    List<PurchaseTotals.BySupplier> sumBySupplier(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            SELECT d FROM Delivery d
            WHERE d.supplier.id = :supplierId
              AND d.status = com.supermarket.delivery.entity.DeliveryStatus.RECEIVED
              AND d.createdAt >= :from AND d.createdAt < :to
            """)
    List<Delivery> findReceived(@Param("supplierId") Long supplierId,
                                @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** What was bought of each product from one supplier in [from, to), biggest spend first. */
    @Query("""
            SELECT p.id AS productId, p.sku AS sku, p.nameAr AS nameAr, p.nameEn AS nameEn,
                   p.unitOfMeasure AS unitOfMeasure, SUM(m.quantity) AS quantity,
                   SUM(ROUND(m.quantity * m.unitCost, 2)) AS totalCost
            FROM StockMovement m JOIN m.delivery d JOIN m.product p
            WHERE d.supplier.id = :supplierId
              AND m.type = com.supermarket.stock.entity.StockMovementType.RECEIVE
              AND d.status = com.supermarket.delivery.entity.DeliveryStatus.RECEIVED
              AND d.createdAt >= :from AND d.createdAt < :to
            GROUP BY p.id, p.sku, p.nameAr, p.nameEn, p.unitOfMeasure
            ORDER BY SUM(ROUND(m.quantity * m.unitCost, 2)) DESC, p.id
            """)
    List<PurchaseTotals.ByProduct> sumByProduct(@Param("supplierId") Long supplierId,
                                                @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
