package com.supermarket.common.security;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

/**
 * {@code @WebMvcTest} slices do not load {@link SecurityConfig}, so {@code @PreAuthorize}
 * rules are silently ignored unless method security is enabled explicitly.
 */
@TestConfiguration
@EnableMethodSecurity
public class MethodSecurityTestConfig {
}
