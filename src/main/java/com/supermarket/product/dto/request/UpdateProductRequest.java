package com.supermarket.product.dto.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.supermarket.common.util.TrimToNullDeserializer;
import com.supermarket.product.entity.UnitOfMeasure;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class UpdateProductRequest {

    @NotBlank(message = "{validation.product.sku.required}")
    @Size(max = 50, message = "{validation.product.sku.size}")
    private String sku;

    @Size(max = 100, message = "{validation.product.barcode.size}")
    private String barcode;

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @NotBlank(message = "{validation.product.nameAr.required}")
    @Size(max = 200, message = "{validation.product.nameAr.size}")
    private String nameAr;

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @Size(max = 200, message = "{validation.product.nameEn.size}")
    private String nameEn;

    @Size(max = 1000, message = "{validation.product.description.size}")
    private String description;

    @NotNull(message = "{validation.product.sellingPrice.required}")
    @DecimalMin(value = "0.01", message = "{validation.product.sellingPrice.min}")
    @Digits(integer = 8, fraction = 2, message = "{validation.product.sellingPrice.digits}")
    private BigDecimal sellingPrice;

    @NotNull(message = "{validation.product.costPrice.required}")
    @DecimalMin(value = "0.01", message = "{validation.product.costPrice.min}")
    @Digits(integer = 8, fraction = 2, message = "{validation.product.costPrice.digits}")
    private BigDecimal costPrice;

    @NotNull(message = "{validation.product.stockQuantity.required}")
    @DecimalMin(value = "0", message = "{validation.product.stockQuantity.min}")
    @Digits(integer = 9, fraction = 3, message = "{validation.product.stockQuantity.digits}")
    private BigDecimal stockQuantity;

    @NotNull(message = "{validation.product.minimumStockLevel.required}")
    @DecimalMin(value = "0", message = "{validation.product.minimumStockLevel.min}")
    @Digits(integer = 9, fraction = 3, message = "{validation.product.minimumStockLevel.digits}")
    private BigDecimal minimumStockLevel;

    @NotNull(message = "{validation.product.unitOfMeasure.required}")
    private UnitOfMeasure unitOfMeasure;

    @NotNull(message = "{validation.product.categoryId.required}")
    @Positive(message = "{validation.product.categoryId.required}")
    private Long categoryId;

    @NotNull(message = "{validation.product.isActive.required}")
    private Boolean isActive;
}
