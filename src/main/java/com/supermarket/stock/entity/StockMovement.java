package com.supermarket.stock.entity;

import com.supermarket.common.entity.BaseEntity;
import com.supermarket.employee.entity.Employee;
import com.supermarket.product.entity.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** One change to a product's stock. Movements are never edited or deleted. */
@Entity
@Table(name = "stock_movements")
@Getter
@Setter
@NoArgsConstructor
public class StockMovement extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 20)
    private StockMovementType type;

    /** Always positive; {@link StockMovementType#isIncoming()} gives the direction. */
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal stockAfter;

    @Column(precision = 10, scale = 2)
    private BigDecimal unitCost;

    @Column(length = 150)
    private String supplierName;

    @Column(length = 100)
    private String supplierInvoiceNumber;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private StockReferenceType referenceType;

    private Long referenceId;

    @Column(columnDefinition = "TEXT")
    private String reason;

    /** Null only for movements the system records on its own (opening balances). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_employee_id")
    private Employee createdBy;
}
