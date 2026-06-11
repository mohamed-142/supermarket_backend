package com.supermarket.employee.service;

import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.employee.dto.request.ChangePasswordRequest;
import com.supermarket.employee.dto.request.CreateEmployeeRequest;
import com.supermarket.employee.dto.request.UpdateEmployeeRequest;
import com.supermarket.employee.dto.response.EmployeeResponse;
import com.supermarket.employee.entity.Employee;
import com.supermarket.employee.entity.Role;
import com.supermarket.employee.mapper.EmployeeMapper;
import com.supermarket.employee.repository.EmployeeRepository;
import com.supermarket.employee.service.impl.EmployeeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock private EmployeeRepository employeeRepository;
    @Mock private EmployeeMapper employeeMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @InjectMocks private EmployeeServiceImpl employeeService;

    private Employee employee;
    private EmployeeResponse employeeResponse;

    @BeforeEach
    void setUp() {
        employee = new Employee();
        ReflectionTestUtils.setField(employee, "id", 1L);
        employee.setUsername("johndoe");
        employee.setPasswordHash("$2a$10$hashed");
        employee.setFullName("John Doe");
        employee.setRole(Role.CASHIER);

        employeeResponse = EmployeeResponse.builder()
                .id(1L)
                .username("johndoe")
                .fullName("John Doe")
                .role(Role.CASHIER)
                .build();
    }

    // --- create ---

    @Test
    void create_success() {
        CreateEmployeeRequest request = new CreateEmployeeRequest();
        request.setUsername("johndoe");
        request.setPassword("password123");
        request.setFullName("John Doe");
        request.setRole(Role.CASHIER);

        when(employeeRepository.existsByUsername("johndoe")).thenReturn(false);
        when(employeeMapper.toEntity(request)).thenReturn(employee);
        when(passwordEncoder.encode("password123")).thenReturn("$2a$10$hashed");
        when(employeeRepository.save(employee)).thenReturn(employee);
        when(employeeMapper.toResponse(employee)).thenReturn(employeeResponse);

        EmployeeResponse result = employeeService.create(request);

        assertThat(result.getUsername()).isEqualTo("johndoe");
        assertThat(result.getRole()).isEqualTo(Role.CASHIER);
        verify(passwordEncoder).encode("password123");
        verify(employeeRepository).save(any(Employee.class));
    }

    @Test
    void create_duplicateUsername_throwsDuplicateResourceException() {
        CreateEmployeeRequest request = new CreateEmployeeRequest();
        request.setUsername("johndoe");

        when(employeeRepository.existsByUsername("johndoe")).thenReturn(true);

        assertThatThrownBy(() -> employeeService.create(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("johndoe");

        verify(employeeRepository, never()).save(any());
    }

    // --- findById ---

    @Test
    void findById_success() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeMapper.toResponse(employee)).thenReturn(employeeResponse);

        EmployeeResponse result = employeeService.findById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUsername()).isEqualTo("johndoe");
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // --- findByUsername ---

    @Test
    void findByUsername_success() {
        when(employeeRepository.findByUsername("johndoe")).thenReturn(Optional.of(employee));
        when(employeeMapper.toResponse(employee)).thenReturn(employeeResponse);

        EmployeeResponse result = employeeService.findByUsername("johndoe");

        assertThat(result.getUsername()).isEqualTo("johndoe");
    }

    @Test
    void findByUsername_notFound_throwsResourceNotFoundException() {
        when(employeeRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.findByUsername("unknown"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("unknown");
    }

    // --- findAll ---

    @Test
    void findAll_success() {
        var pageable = PageRequest.of(0, 25);
        when(employeeRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(employee), pageable, 1));
        when(employeeMapper.toResponse(employee)).thenReturn(employeeResponse);

        PagedResponse<EmployeeResponse> result = employeeService.findAll(pageable);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getUsername()).isEqualTo("johndoe");
        assertThat(result.getMeta().getTotalElements()).isEqualTo(1);
    }

    // --- update ---

    @Test
    void update_success() {
        UpdateEmployeeRequest request = new UpdateEmployeeRequest();
        request.setFullName("John Updated");
        request.setRole(Role.ADMIN);

        EmployeeResponse updated = EmployeeResponse.builder()
                .id(1L).username("johndoe").fullName("John Updated").role(Role.ADMIN).build();

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeRepository.save(employee)).thenReturn(employee);
        when(employeeMapper.toResponse(employee)).thenReturn(updated);

        EmployeeResponse result = employeeService.update(1L, request);

        assertThat(result.getFullName()).isEqualTo("John Updated");
        assertThat(result.getRole()).isEqualTo(Role.ADMIN);
        verify(employeeMapper).updateEntity(request, employee);
    }

    @Test
    void update_notFound_throwsResourceNotFoundException() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.update(99L, new UpdateEmployeeRequest()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // --- changePassword ---

    @Test
    void changePassword_success() {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setNewPassword("newPassword123");

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(passwordEncoder.encode("newPassword123")).thenReturn("$2a$10$newHashed");

        employeeService.changePassword(1L, request);

        assertThat(employee.getPasswordHash()).isEqualTo("$2a$10$newHashed");
        verify(employeeRepository).save(employee);
    }

    @Test
    void changePassword_notFound_throwsResourceNotFoundException() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.changePassword(99L, new ChangePasswordRequest()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // --- delete ---

    @Test
    void delete_success() {
        when(employeeRepository.existsById(1L)).thenReturn(true);

        employeeService.delete(1L);

        verify(employeeRepository).deleteById(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(employeeRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> employeeService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");

        verify(employeeRepository, never()).deleteById(any());
    }
}
