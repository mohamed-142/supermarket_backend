package com.supermarket.stock.mapper;

import com.supermarket.stock.dto.response.StockMovementResponse;
import com.supermarket.stock.entity.StockMovement;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface StockMovementMapper {

    @Mapping(target = "productId",        source = "product.id")
    @Mapping(target = "productSku",       source = "product.sku")
    @Mapping(target = "productNameAr",    source = "product.nameAr")
    @Mapping(target = "productNameEn",    source = "product.nameEn")
    @Mapping(target = "unitOfMeasure",    source = "product.unitOfMeasure")
    @Mapping(target = "employeeUsername", source = "createdBy.username")
    StockMovementResponse toResponse(StockMovement movement);
}
