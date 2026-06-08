package com.supermarket.employee.service;

import com.supermarket.employee.dto.request.LoginRequest;
import com.supermarket.employee.dto.response.AuthResponse;

public interface AuthService {

    AuthResponse login(LoginRequest request);
}
