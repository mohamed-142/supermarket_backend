package com.supermarket.product.dto.request;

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

    @NotBlank(message = "SKU is required")
    @Size(max = 50, message = "SKU must not exceed 50 characters")
    private String sku;

    @Size(max = 100, message = "Barcode must not exceed 100 characters")
    private String barcode;

    @NotBlank(message = "Name is required")
    @Size(max = 200, message = "Name must not exceed 200 characters")
    private String name;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;

    @NotNull(message = "Selling price is required")
    @DecimalMin(value = "0.01", message = "Selling price must be greater than 0")
    @Digits(integer = 8, fraction = 2, message = "Selling price must have at most 8 integer and 2 decimal digits")
    private BigDecimal sellingPrice;

    @NotNull(message = "Cost price is required")
    @DecimalMin(value = "0.01", message = "Cost price must be greater than 0")
    @Digits(integer = 8, fraction = 2, message = "Cost price must have at most 8 integer and 2 decimal digits")
    private BigDecimal costPrice;

    @NotNull(message = "Stock quantity is required")
    @DecimalMin(value = "0", message = "Stock quantity cannot be negative")
    @Digits(integer = 9, fraction = 3, message = "Stock quantity must have at most 3 decimal places")
    private BigDecimal stockQuantity;

    @NotNull(message = "Minimum stock level is required")
    @DecimalMin(value = "0", message = "Minimum stock level cannot be negative")
    @Digits(integer = 9, fraction = 3, message = "Minimum stock level must have at most 3 decimal places")
    private BigDecimal minimumStockLevel;

    @NotNull(message = "Unit of measure is required")
    private UnitOfMeasure unitOfMeasure;

    @NotNull(message = "Category is required")
    @Positive(message = "Category is required")
    private Long categoryId;

    @NotNull(message = "isActive is required")
    private Boolean isActive;
}
