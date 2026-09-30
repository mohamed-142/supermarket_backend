package com.supermarket.employee.controller;

import com.supermarket.common.security.MethodSecurityTestConfig;
import org.springframework.context.annotation.Import;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.security.CustomUserDetailsService;
import com.supermarket.common.security.JwtService;
import com.supermarket.employee.dto.request.ChangePasswordRequest;
import com.supermarket.employee.dto.request.CreateEmployeeRequest;
import com.supermarket.employee.dto.request.UpdateEmployeeRequest;
import com.supermarket.employee.dto.response.EmployeeResponse;
import com.supermarket.employee.entity.Role;
import com.supermarket.employee.service.EmployeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(MethodSecurityTestConfig.class)
@WebMvcTest(value = EmployeeController.class, excludeAutoConfiguration = org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class)
class EmployeeControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockBean EmployeeService employeeService;
    @MockBean JwtService jwtService;
    @MockBean CustomUserDetailsService userDetailsService;

    private EmployeeResponse employeeResponse;

    @BeforeEach
    void setUp() {
        employeeResponse = EmployeeResponse.builder()
                .id(1L)
                .username("johndoe")
                .fullName("John Doe")
                .role(Role.CASHIER)
                .build();
    }

    // --- GET /api/employees/me ---

    @Test
    @WithMockUser(username = "johndoe")
    void getMe_authenticated_returns200() throws Exception {
        when(employeeService.findByUsername("johndoe")).thenReturn(employeeResponse);

        mockMvc.perform(get("/api/employees/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.username").value("johndoe"))
                .andExpect(jsonPath("$.data.role").value("CASHIER"));
    }

    @Test
    void getMe_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/employees/me"))
                .andExpect(status().isUnauthorized());
    }

    // --- GET /api/employees ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllEmployees_asAdmin_returns200WithPagedStructure() throws Exception {
        PagedResponse<EmployeeResponse> paged = PagedResponse.<EmployeeResponse>builder()
                .items(List.of(employeeResponse))
                .meta(PagedResponse.Meta.builder().page(0).size(25).totalElements(1).totalPages(1).build())
                .build();
        when(employeeService.findAll(any())).thenReturn(paged);

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].username").value("johndoe"))
                .andExpect(jsonPath("$.data.meta.totalElements").value(1));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void getAllEmployees_asCashier_returns403() throws Exception {
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isForbidden());
    }

    // --- GET /api/employees/{id} ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void getEmployeeById_found_returns200() throws Exception {
        when(employeeService.findById(1L)).thenReturn(employeeResponse);

        mockMvc.perform(get("/api/employees/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("johndoe"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getEmployeeById_notFound_returns404() throws Exception {
        when(employeeService.findById(99L))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.EMPLOYEE_NOT_FOUND, 99L));

        mockMvc.perform(get("/api/employees/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    // --- POST /api/employees ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void createEmployee_asAdmin_returns201() throws Exception {
        CreateEmployeeRequest request = new CreateEmployeeRequest();
        request.setUsername("johndoe");
        request.setPassword("password123");
        request.setFullName("John Doe");
        request.setRole(Role.CASHIER);

        when(employeeService.create(any())).thenReturn(employeeResponse);

        mockMvc.perform(post("/api/employees")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.username").value("johndoe"));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void createEmployee_asCashier_returns403() throws Exception {
        CreateEmployeeRequest request = new CreateEmployeeRequest();
        request.setUsername("johndoe");
        request.setPassword("password123");
        request.setFullName("John Doe");
        request.setRole(Role.CASHIER);

        mockMvc.perform(post("/api/employees")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createEmployee_shortPassword_returns400() throws Exception {
        CreateEmployeeRequest request = new CreateEmployeeRequest();
        request.setUsername("johndoe");
        request.setPassword("short");
        request.setFullName("John Doe");
        request.setRole(Role.CASHIER);

        mockMvc.perform(post("/api/employees")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.password").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createEmployee_duplicateUsername_returns409() throws Exception {
        CreateEmployeeRequest request = new CreateEmployeeRequest();
        request.setUsername("johndoe");
        request.setPassword("password123");
        request.setFullName("John Doe");
        request.setRole(Role.CASHIER);

        when(employeeService.create(any()))
                .thenThrow(new DuplicateResourceException(ErrorMessage.EMPLOYEE_USERNAME_TAKEN, "johndoe"));

        mockMvc.perform(post("/api/employees")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    // --- PUT /api/employees/{id} ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateEmployee_asAdmin_returns200() throws Exception {
        UpdateEmployeeRequest request = new UpdateEmployeeRequest();
        request.setFullName("John Updated");
        request.setRole(Role.ADMIN);

        EmployeeResponse updated = EmployeeResponse.builder()
                .id(1L).username("johndoe").fullName("John Updated").role(Role.ADMIN).build();

        when(employeeService.update(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/employees/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("John Updated"))
                .andExpect(jsonPath("$.data.role").value("ADMIN"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateEmployee_notFound_returns404() throws Exception {
        UpdateEmployeeRequest request = new UpdateEmployeeRequest();
        request.setFullName("Updated");
        request.setRole(Role.CASHIER);

        when(employeeService.update(eq(99L), any()))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.EMPLOYEE_NOT_FOUND, 99L));

        mockMvc.perform(put("/api/employees/99")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    // --- PATCH /api/employees/{id}/password ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void changePassword_asAdmin_returns200() throws Exception {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setNewPassword("newPassword123");

        mockMvc.perform(patch("/api/employees/1/password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void changePassword_shortPassword_returns400() throws Exception {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setNewPassword("short");

        mockMvc.perform(patch("/api/employees/1/password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.newPassword").exists());
    }

    // --- DELETE /api/employees/{id} ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteEmployee_asAdmin_returns204() throws Exception {
        mockMvc.perform(delete("/api/employees/1")
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteEmployee_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException(ErrorMessage.EMPLOYEE_NOT_FOUND, 99L))
                .when(employeeService).delete(99L);

        mockMvc.perform(delete("/api/employees/99")
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }
}
