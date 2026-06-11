package com.supermarket.customer.dto.response;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class CustomerAddressResponse {

    private Long id;
    private Long customerId;
    private String label;
    private String addressLine;
    private String city;
    private String notes;
    private Boolean isDefault;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
