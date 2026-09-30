package com.supermarket.product.mapper;

import com.supermarket.product.dto.request.CreateProductRequest;
import com.supermarket.product.dto.request.UpdateProductRequest;
import com.supermarket.product.dto.response.ProductResponse;
import com.supermarket.product.dto.response.ProductScanResponse;
import com.supermarket.product.entity.Product;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.math.BigDecimal;

@Mapper(componentModel = "spring", unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface ProductMapper {

    @Mapping(target = "categoryId",   source = "category.id")
    @Mapping(target = "categoryNameAr", source = "category.nameAr")
    @Mapping(target = "categoryNameEn", source = "category.nameEn")
    ProductResponse toResponse(Product product);

    @Mapping(target = "product", source = "product")
    ProductScanResponse toScanResponse(Product product, BigDecimal quantity, boolean scaleLabel);

    @Mapping(target = "id",               ignore = true)
    @Mapping(target = "createdAt",        ignore = true)
    @Mapping(target = "updatedAt",        ignore = true)
    @Mapping(target = "category",         ignore = true)
    @Mapping(target = "isActive",         ignore = true)
    @Mapping(target = "stockQuantity",    ignore = true)
    Product toEntity(CreateProductRequest request);

    @Mapping(target = "id",       ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "category",  ignore = true)
    @Mapping(target = "stockQuantity", ignore = true)
    void updateEntity(UpdateProductRequest request, @MappingTarget Product product);
}
