package com.supermarket.supplier.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class SupplierResponse {

    private final Long id;
    private final String nameAr;
    private final String nameEn;
    private final String companyName;
    private final String mobile;
    private final Boolean isActive;
    /** The built-in "New external supplier": choosing it needs a note saying who delivered. */
    private final Boolean isPlaceholder;
    /** The photo is fetched from {@code GET /api/suppliers/{id}/image}. */
    private final Boolean hasImage;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
}
