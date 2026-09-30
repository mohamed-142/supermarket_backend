package com.supermarket.category.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class CategoryResponse {

    private final Long id;
    private final String nameAr;
    private final String nameEn;
    private final String description;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
}
