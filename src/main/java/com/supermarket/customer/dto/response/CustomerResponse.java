package com.supermarket.customer.dto.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class CustomerResponse {

    private Long id;
    private String customerCode;
    private String fullName;
    private String phone;
    private String email;
    private BigDecimal accountBalance;
    private BigDecimal creditLimit;
    private Boolean isCreditEnabled;
    private Boolean isAppEnabled;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
