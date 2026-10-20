package com.supermarket.delivery.dto.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.supermarket.common.util.TrimToNullDeserializer;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CancelDeliveryRequest {

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @NotBlank(message = "{validation.delivery.cancelReason.required}")
    @Size(max = 500, message = "{validation.delivery.cancelReason.size}")
    private String reason;
}
