package com.supermarket.employee.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ChangePasswordRequest {

    @NotBlank(message = "{validation.employee.newPassword.required}")
    @Size(min = 8, message = "{validation.employee.newPassword.size}")
    private String newPassword;
}
