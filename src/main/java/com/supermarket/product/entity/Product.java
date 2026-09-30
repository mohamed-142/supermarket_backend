package com.supermarket.product.entity;

import com.supermarket.category.entity.Category;
import com.supermarket.common.entity.BaseEntity;
import com.supermarket.common.util.LocalizedName;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
public class Product extends BaseEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String sku;

    @Column(unique = true, length = 100)
    private String barcode;

    /** Required for new and edited products; null only on rows from before the Arabic name existed. */
    @Column(length = 200)
    private String nameAr;

    @Column(length = 200)
    private String nameEn;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal sellingPrice;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal costPrice;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal stockQuantity;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal minimumStockLevel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private UnitOfMeasure unitOfMeasure;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false)
    private Boolean isActive;

    /** Both names, for messages shown in the reader's language. */
    public LocalizedName localizedName() {
        return new LocalizedName(nameAr, nameEn);
    }
}
