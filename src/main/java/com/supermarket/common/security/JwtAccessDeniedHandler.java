package com.supermarket.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.ErrorMessages;
import com.supermarket.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        String principal = request.getUserPrincipal() != null ? request.getUserPrincipal().getName() : "unknown";
        log.warn("Access denied to '{}' for user '{}': {}", request.getRequestURI(), principal,
                accessDeniedException.getMessage());
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(),
                ApiResponse.error(ErrorMessages.format(ErrorMessage.ACCESS_DENIED, ErrorMessages.localeOf(request))));
    }
}
