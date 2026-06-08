package com.supermarket.common.security;

import com.supermarket.employee.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final EmployeeRepository employeeRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return employeeRepository.findByUsername(username)
                .map(employee -> {
                    log.debug("Loaded user details for username='{}'", username);
                    return new EmployeeDetails(employee);
                })
                .orElseThrow(() -> {
                    log.warn("User not found during authentication: username='{}'", username);
                    return new UsernameNotFoundException("Employee not found: " + username);
                });
    }
}
