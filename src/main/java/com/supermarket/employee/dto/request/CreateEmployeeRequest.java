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
public class CreateEmployeeRequest {

    @NotBlank(message = "{validation.employee.username.required}")
    @Size(min = 3, max = 50, message = "{validation.employee.username.size}")
    private String username;

    @NotBlank(message = "{validation.employee.password.required}")
    @Size(min = 8, message = "{validation.employee.password.size}")
    private String password;

    @NotBlank(message = "{validation.employee.fullName.required}")
    @Size(max = 100, message = "{validation.employee.fullName.size}")
    private String fullName;

    @NotNull(message = "{validation.employee.role.required}")
    private Role role;
}
