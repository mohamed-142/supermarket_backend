package com.supermarket.customer.mapper;

import com.supermarket.customer.dto.request.CreateCustomerRequest;
import com.supermarket.customer.dto.request.UpdateCustomerRequest;
import com.supermarket.customer.dto.response.CustomerResponse;
import com.supermarket.customer.entity.Customer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface CustomerMapper {

    CustomerResponse toResponse(Customer customer);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "customerCode", ignore = true)
    @Mapping(target = "passwordHash", ignore = true)
    @Mapping(target = "accountBalance", ignore = true)
    @Mapping(target = "isAppEnabled", ignore = true)
    @Mapping(target = "addresses", ignore = true)
    Customer toEntity(CreateCustomerRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "customerCode", ignore = true)
    @Mapping(target = "passwordHash", ignore = true)
    @Mapping(target = "accountBalance", ignore = true)
    @Mapping(target = "addresses", ignore = true)
    void updateEntity(UpdateCustomerRequest request, @MappingTarget Customer customer);
}
