package com.supermarket.category.dto.request;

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
public class UpdateCategoryRequest {

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @NotBlank(message = "{validation.category.nameAr.required}")
    @Size(max = 100, message = "{validation.category.nameAr.size}")
    private String nameAr;

    @JsonDeserialize(using = TrimToNullDeserializer.class)
    @Size(max = 100, message = "{validation.category.nameEn.size}")
    private String nameEn;

    @Size(max = 500, message = "{validation.category.description.size}")
    private String description;
}
