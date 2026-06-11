package com.supermarket.common.security;

import org.springframework.security.test.context.support.WithSecurityContext;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@WithSecurityContext(factory = WithMockEmployeeSecurityContextFactory.class)
public @interface WithMockEmployee {
    long id() default 1L;
    String username() default "testuser";
    String role() default "ADMIN";
}
