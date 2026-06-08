package com.supermarket.cashier.entity;

import com.supermarket.common.entity.BaseEntity;
import com.supermarket.employee.entity.Employee;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "cashier_sessions")
@Getter
@Setter
@NoArgsConstructor
public class CashierSession extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false)
    private LocalDateTime openedAt;

    private LocalDateTime closedAt;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal openingCash;

    @Column(precision = 10, scale = 2)
    private BigDecimal closingCash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private SessionStatus status;
}
