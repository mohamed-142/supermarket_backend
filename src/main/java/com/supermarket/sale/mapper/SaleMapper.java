package com.supermarket.sale.mapper;

import com.supermarket.sale.dto.response.SaleItemResponse;
import com.supermarket.sale.dto.response.SaleResponse;
import com.supermarket.sale.entity.Sale;
import com.supermarket.sale.entity.SaleItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface SaleMapper {

    @Mapping(target = "employeeId",       source = "employee.id")
    @Mapping(target = "employeeUsername", source = "employee.username")
    @Mapping(target = "sessionId",        source = "session.id")
    SaleResponse toResponse(Sale sale);

    @Mapping(target = "productId",   source = "product.id")
    @Mapping(target = "productNameAr", source = "product.nameAr")
    @Mapping(target = "productNameEn", source = "product.nameEn")
    @Mapping(target = "productSku",  source = "product.sku")
    @Mapping(target = "unitOfMeasure", source = "product.unitOfMeasure")
    SaleItemResponse toResponse(SaleItem item);
}
