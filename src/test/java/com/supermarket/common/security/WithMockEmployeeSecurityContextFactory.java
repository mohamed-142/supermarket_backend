package com.supermarket.common.security;

import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.entity.Role;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContextFactory;
import org.springframework.test.util.ReflectionTestUtils;

public class WithMockEmployeeSecurityContextFactory
        implements WithSecurityContextFactory<WithMockEmployee> {

    @Override
    public SecurityContext createSecurityContext(WithMockEmployee annotation) {
        Employee employee = new Employee();
        ReflectionTestUtils.setField(employee, "id", annotation.id());
        employee.setUsername(annotation.username());
        employee.setFullName("Test User");
        employee.setPasswordHash("hashed");
        employee.setRole(Role.valueOf(annotation.role()));

        EmployeeDetails principal = new EmployeeDetails(employee);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        return context;
    }
}
