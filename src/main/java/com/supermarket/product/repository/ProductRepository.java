package com.supermarket.product.repository;

import com.supermarket.product.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    boolean existsBySku(String sku);
    boolean existsBySkuAndIdNot(String sku, Long id);

    Optional<Product> findByBarcode(String barcode);

    Optional<Product> findBySku(String sku);

    boolean existsByBarcode(String barcode);
    boolean existsByBarcodeAndIdNot(String barcode, Long id);

    List<Product> findByCategoryId(Long categoryId);

    List<Product> findByStockQuantityLessThanEqualAndIsActiveTrue(BigDecimal threshold);

    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.stockQuantity <= p.minimumStockLevel ORDER BY p.stockQuantity ASC")
    List<Product> findLowStockProducts();

    /**
     * Loads products with a row-level write lock so concurrent sales of the same product are serialised.
     * Ordered by id so that every transaction acquires locks in the same order (no deadlocks).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id IN :ids ORDER BY p.id")
    List<Product> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);
}
