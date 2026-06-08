package com.supermarket.employee.dto.response;

import com.supermarket.employee.entity.Role;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class EmployeeResponse {

    private final Long id;
    private final String username;
    private final String fullName;
    private final Role role;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
}
