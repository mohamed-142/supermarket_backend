package com.supermarket.supplier.dto.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.supermarket.common.util.TrimToNullDeserializer;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateSupplierRequest {

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @NotBlank(message = "{validation.supplier.nameAr.required}")
    @Size(max = 150, message = "{validation.supplier.nameAr.size}")
    private String nameAr;

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @Size(max = 150, message = "{validation.supplier.nameEn.size}")
    private String nameEn;

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @Size(max = 150, message = "{validation.supplier.companyName.size}")
    private String companyName;

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @Size(max = 20, message = "{validation.supplier.mobile.size}")
    private String mobile;

    @NotNull(message = "{validation.supplier.isActive.required}")
    private Boolean isActive;
}
