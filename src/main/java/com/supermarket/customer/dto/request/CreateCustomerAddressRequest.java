package com.supermarket.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateCustomerAddressRequest {

    @NotBlank(message = "{validation.address.label.required}")
    @Size(max = 50, message = "{validation.address.label.size}")
    private String label;

    @NotBlank(message = "{validation.address.addressLine.required}")
    @Size(max = 255, message = "{validation.address.addressLine.size}")
    private String addressLine;

    @NotBlank(message = "{validation.address.city.required}")
    @Size(max = 100, message = "{validation.address.city.size}")
    private String city;

    private String notes;

    private Boolean isDefault = Boolean.FALSE;
}
