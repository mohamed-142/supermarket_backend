package com.supermarket.supplier.mapper;

import com.supermarket.supplier.dto.request.CreateSupplierRequest;
import com.supermarket.supplier.dto.request.UpdateSupplierRequest;
import com.supermarket.supplier.dto.response.SupplierResponse;
import com.supermarket.supplier.entity.Supplier;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface SupplierMapper {

    @Mapping(target = "hasImage", expression = "java(supplier.getProfileImageKey() != null)")
    SupplierResponse toResponse(Supplier supplier);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "profileImageKey", ignore = true)
    @Mapping(target = "isActive", ignore = true)
    @Mapping(target = "isPlaceholder", ignore = true)
    Supplier toEntity(CreateSupplierRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "profileImageKey", ignore = true)
    @Mapping(target = "isPlaceholder", ignore = true)
    void updateEntity(UpdateSupplierRequest request, @MappingTarget Supplier supplier);
}
