package com.supermarket.delivery.mapper;

import com.supermarket.delivery.dto.response.DeliveryLineResponse;
import com.supermarket.delivery.dto.response.DeliveryResponse;
import com.supermarket.delivery.dto.response.DeliverySummaryResponse;
import com.supermarket.delivery.entity.Delivery;
import com.supermarket.delivery.entity.DeliveryPhoto;
import com.supermarket.stock.entity.StockMovement;
import com.supermarket.stock.entity.StockMovementType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = "spring", unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface DeliveryMapper {

    @Mapping(target = "supplierId",            source = "supplier.id")
    @Mapping(target = "supplierNameAr",        source = "supplier.nameAr")
    @Mapping(target = "supplierNameEn",        source = "supplier.nameEn")
    @Mapping(target = "supplierIsPlaceholder", source = "supplier.isPlaceholder")
    @Mapping(target = "cancelledByUsername",   source = "cancelledBy.username")
    @Mapping(target = "createdByUsername",     source = "createdBy.username")
    @Mapping(target = "lines",                 expression = "java(lines(delivery))")
    @Mapping(target = "photoIds",              expression = "java(photoIds(delivery))")
    DeliveryResponse toResponse(Delivery delivery);

    @Mapping(target = "supplierId",            source = "supplier.id")
    @Mapping(target = "supplierNameAr",        source = "supplier.nameAr")
    @Mapping(target = "supplierNameEn",        source = "supplier.nameEn")
    @Mapping(target = "supplierIsPlaceholder", source = "supplier.isPlaceholder")
    @Mapping(target = "createdByUsername",     source = "createdBy.username")
    @Mapping(target = "lineCount",             expression = "java(receipts(delivery).size())")
    @Mapping(target = "photoCount",            expression = "java(delivery.getPhotos().size())")
    DeliverySummaryResponse toSummary(Delivery delivery);

    @Mapping(target = "movementId",    source = "id")
    @Mapping(target = "productId",     source = "product.id")
    @Mapping(target = "productSku",    source = "product.sku")
    @Mapping(target = "productNameAr", source = "product.nameAr")
    @Mapping(target = "productNameEn", source = "product.nameEn")
    @Mapping(target = "unitOfMeasure", source = "product.unitOfMeasure")
    @Mapping(target = "lineTotal",     expression = "java(Delivery.lineTotal(movement.getQuantity(), movement.getUnitCost()))")
    DeliveryLineResponse toLine(StockMovement movement);

    default List<DeliveryLineResponse> lines(Delivery delivery) {
        return receipts(delivery).stream().map(this::toLine).toList();
    }

    /** The delivered lines, without the movements that took a cancelled delivery back out. */
    default List<StockMovement> receipts(Delivery delivery) {
        return delivery.getMovements().stream()
                .filter(movement -> movement.getType() == StockMovementType.RECEIVE)
                .toList();
    }

    default List<Long> photoIds(Delivery delivery) {
        return delivery.getPhotos().stream().map(DeliveryPhoto::getId).toList();
    }
}
