package com.supermarket.delivery.entity;

import com.supermarket.common.entity.BaseEntity;
import com.supermarket.employee.entity.Employee;
import com.supermarket.stock.entity.StockMovement;
import com.supermarket.supplier.entity.Supplier;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Goods received from one supplier at one time. Its lines are the RECEIVE stock movements linked to it;
 * a cancelled delivery also has the movements that took those lines back out.
 */
@Entity
@Table(name = "deliveries")
@Getter
@Setter
@NoArgsConstructor
public class Delivery extends BaseEntity {

    private static final int MONEY_SCALE = 2;

    @Column(nullable = false, unique = true, length = 20, updatable = false)
    private String deliveryNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Column(length = 255)
    private String supplierNote;

    @Column(length = 100)
    private String invoiceNumber;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCost;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeliveryStatus status = DeliveryStatus.RECEIVED;

    @Column(columnDefinition = "TEXT")
    private String cancelReason;

    private LocalDateTime cancelledAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancelled_by_employee_id")
    private Employee cancelledBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_employee_id", nullable = false, updatable = false)
    private Employee createdBy;

    @OneToMany(mappedBy = "delivery")
    @OrderBy("id")
    @BatchSize(size = 50)
    private List<StockMovement> movements = new ArrayList<>();

    @OneToMany(mappedBy = "delivery", cascade = CascadeType.ALL)
    @OrderBy("id")
    @BatchSize(size = 50)
    private List<DeliveryPhoto> photos = new ArrayList<>();

    /** What one delivered line cost: quantity x unit cost, rounded to the piastre. The total is their sum. */
    public static BigDecimal lineTotal(BigDecimal quantity, BigDecimal unitCost) {
        return quantity.multiply(unitCost).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
