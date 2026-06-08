package com.supermarket.employee.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class AuthResponse {

    private final Long id;
    private final String token;
    private final String username;
    private final String role;
}
