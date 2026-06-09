package com.supermarket.cashier.mapper;

import com.supermarket.cashier.dto.response.CashierSessionResponse;
import com.supermarket.cashier.entity.CashierSession;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Mapper(componentModel = "spring", unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface CashierSessionMapper {

    @Mapping(target = "employeeId",          source = "employee.id")
    @Mapping(target = "employeeUsername",    source = "employee.username")
    @Mapping(target = "employeeFullName",    source = "employee.fullName")
    @Mapping(target = "expectedClosingCash", ignore = true)
    CashierSessionResponse toResponse(CashierSession session);

    default OffsetDateTime map(LocalDateTime ldt) {
        return ldt == null ? null : ldt.atOffset(ZoneOffset.UTC);
    }
}
