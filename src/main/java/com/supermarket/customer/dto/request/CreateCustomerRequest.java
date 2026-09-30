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

    @NotBlank(message = "{validation.customer.fullName.required}")
    @Size(max = 100, message = "{validation.customer.fullName.size}")
    private String fullName;

    @NotBlank(message = "{validation.customer.phone.required}")
    @Size(max = 20, message = "{validation.customer.phone.size}")
    private String phone;

    @Size(max = 150, message = "{validation.customer.email.size}")
    @Email(message = "{validation.customer.email.email}")
    private String email;

    @DecimalMin(value = "0.00", message = "{validation.customer.creditLimit.min}")
    private BigDecimal creditLimit = BigDecimal.ZERO;

    private Boolean isCreditEnabled = Boolean.FALSE;

    private Boolean isActive = Boolean.TRUE;
}
