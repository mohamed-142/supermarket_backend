package com.supermarket.customer.dto.request;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class CreateCustomerRequest {

    @NotBlank(message = "Full name is required")
    @Size(max = 100, message = "Full name must not exceed 100 characters")
    private String fullName;

    @NotBlank(message = "Phone is required")
    @Size(max = 20, message = "Phone must not exceed 20 characters")
    private String phone;

    @Size(max = 150, message = "Email must not exceed 150 characters")
    @Email(message = "Email must be a valid email address")
    private String email;

    @DecimalMin(value = "0.00", message = "Credit limit must be zero or positive")
    private BigDecimal creditLimit = BigDecimal.ZERO;

    private Boolean isCreditEnabled = Boolean.FALSE;

    private Boolean isActive = Boolean.TRUE;
}
