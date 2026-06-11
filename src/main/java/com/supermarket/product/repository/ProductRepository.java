package com.supermarket.product.repository;

import com.supermarket.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    boolean existsBySku(String sku);
    boolean existsBySkuAndIdNot(String sku, Long id);

    Optional<Product> findByBarcode(String barcode);

    boolean existsByBarcode(String barcode);
    boolean existsByBarcodeAndIdNot(String barcode, Long id);

    List<Product> findByCategoryId(Long categoryId);

    List<Product> findByStockQuantityLessThanEqualAndIsActiveTrue(Integer threshold);

    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.stockQuantity <= p.minimumStockLevel ORDER BY p.stockQuantity ASC")
    List<Product> findLowStockProducts();
}
