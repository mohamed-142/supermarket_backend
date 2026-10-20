package com.supermarket.delivery.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** The real supplier a delivery recorded under "New external supplier" came from. */
@Getter
@Setter
@NoArgsConstructor
public class MoveDeliveryRequest {

    @NotNull(message = "{validation.delivery.moveSupplierId.required}")
    private Long supplierId;
}
