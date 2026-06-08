package com.supermarket.employee.service.impl;

import com.supermarket.common.security.CustomUserDetailsService;
import com.supermarket.common.security.EmployeeDetails;
import com.supermarket.common.security.JwtService;
import com.supermarket.employee.dto.request.LoginRequest;
import com.supermarket.employee.dto.response.AuthResponse;
import com.supermarket.employee.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @Override
    public AuthResponse login(LoginRequest request) {
        log.debug("Login attempt for username='{}'", request.getUsername());
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );

            EmployeeDetails employeeDetails = (EmployeeDetails) authentication.getPrincipal();
            String token = jwtService.generateToken(employeeDetails);

            log.info("Employee '{}' authenticated successfully, role={}",
                    request.getUsername(),
                    employeeDetails.getAuthorities().iterator().next().getAuthority());

            return AuthResponse.builder()
                    .id(employeeDetails.getId())
                    .token(token)
                    .username(employeeDetails.getUsername())
                    .role(employeeDetails.getAuthorities().iterator().next().getAuthority().replace("ROLE_", ""))
                    .build();
        } catch (org.springframework.security.core.AuthenticationException ex) {
            log.warn("Authentication failed for username='{}': {}", request.getUsername(), ex.getMessage());
            throw ex;
        }
    }
}
