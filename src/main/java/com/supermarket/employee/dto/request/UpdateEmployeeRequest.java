package com.supermarket.employee.dto.request;

import com.supermarket.employee.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateEmployeeRequest {

    @NotBlank(message = "{validation.employee.fullName.required}")
    @Size(max = 100, message = "{validation.employee.fullName.size}")
    private String fullName;

    @NotNull(message = "{validation.employee.role.required}")
    private Role role;
}
