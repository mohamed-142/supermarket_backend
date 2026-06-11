package com.supermarket.customer.mapper;

import com.supermarket.customer.dto.response.CustomerLedgerResponse;
import com.supermarket.customer.entity.CustomerLedger;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CustomerLedgerMapper {

    @Mapping(source = "customer.id",              target = "customerId")
    @Mapping(source = "session.id",               target = "sessionId")
    @Mapping(source = "createdByEmployee.id",     target = "createdByEmployeeId")
    @Mapping(source = "createdByEmployee.fullName", target = "createdByEmployeeName")
    CustomerLedgerResponse toResponse(CustomerLedger entry);
}
