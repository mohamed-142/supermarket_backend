package com.supermarket.customer.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.security.CustomUserDetailsService;
import com.supermarket.common.security.JwtService;
import com.supermarket.common.security.MethodSecurityTestConfig;
import com.supermarket.customer.dto.request.CreateCustomerRequest;
import com.supermarket.customer.dto.request.UpdateCustomerRequest;
import com.supermarket.customer.dto.response.CustomerResponse;
import com.supermarket.customer.service.CustomerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(MethodSecurityTestConfig.class)
@WebMvcTest(value = CustomerController.class, excludeAutoConfiguration = org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class)
class CustomerControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockBean CustomerService customerService;
    @MockBean JwtService jwtService;
    @MockBean CustomUserDetailsService userDetailsService;

    private CustomerResponse customerResponse;

    @BeforeEach
    void setUp() {
        customerResponse = new CustomerResponse();
        customerResponse.setId(1L);
        customerResponse.setCustomerCode("CUST-ABCD1234");
        customerResponse.setFullName("Sara Ali");
        customerResponse.setPhone("01000000000");
    }

    // --- POST /api/customers ---

    @Test
    @WithMockUser(roles = "CASHIER")
    void create_asCashier_returns201() throws Exception {
        when(customerService.create(any())).thenReturn(customerResponse);

        mockMvc.perform(post("/api/customers").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.customerCode").value("CUST-ABCD1234"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void create_missingPhoneAndInvalidEmail_returns400() throws Exception {
        CreateCustomerRequest request = validCreateRequest();
        request.setPhone(" ");
        request.setEmail("not-an-email");

        mockMvc.perform(post("/api/customers").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.phone").exists())
                .andExpect(jsonPath("$.data.email").exists());
        verifyNoInteractions(customerService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void create_duplicatePhone_returns409() throws Exception {
        when(customerService.create(any()))
                .thenThrow(new DuplicateResourceException(ErrorMessage.CUSTOMER_PHONE_TAKEN, "01000000000"));

        mockMvc.perform(post("/api/customers").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isConflict());
    }

    @Test
    void create_unauthenticated_returns401() throws Exception {
        mockMvc.perform(post("/api/customers").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isUnauthorized());
    }

    // --- GET /api/customers/{id} ---

    @Test
    @WithMockUser(roles = "CASHIER")
    void findById_returns200() throws Exception {
        when(customerService.findById(1L)).thenReturn(customerResponse);

        mockMvc.perform(get("/api/customers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Sara Ali"));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void findById_notFound_returns404() throws Exception {
        when(customerService.findById(99L)).thenThrow(new ResourceNotFoundException(ErrorMessage.CUSTOMER_NOT_FOUND, 99L));

        mockMvc.perform(get("/api/customers/99"))
                .andExpect(status().isNotFound());
    }

    // --- GET /api/customers ---

    @Test
    @WithMockUser(roles = "CASHIER")
    void findAll_passesFiltersAndCapsPageSize() throws Exception {
        PagedResponse<CustomerResponse> paged = PagedResponse.<CustomerResponse>builder()
                .items(List.of(customerResponse))
                .meta(PagedResponse.Meta.builder().page(0).size(100).totalElements(1).totalPages(1).build())
                .build();
        when(customerService.findAll(eq("sara"), eq(true), any())).thenReturn(paged);

        mockMvc.perform(get("/api/customers")
                        .param("search", "sara")
                        .param("activeOnly", "true")
                        .param("size", "500")
                        .param("sort", "createdAt,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].phone").value("01000000000"));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(customerService).findAll(eq("sara"), eq(true), pageable.capture());
        assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
        assertThat(pageable.getValue().getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    // --- PUT /api/customers/{id} ---

    @Test
    @WithMockUser(roles = "CASHIER")
    void update_returns200() throws Exception {
        when(customerService.update(eq(1L), any())).thenReturn(customerResponse);

        mockMvc.perform(put("/api/customers/1").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Customer updated successfully"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void update_blankName_returns400() throws Exception {
        UpdateCustomerRequest request = validUpdateRequest();
        request.setFullName("");

        mockMvc.perform(put("/api/customers/1").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.fullName").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void update_notFound_returns404() throws Exception {
        when(customerService.update(eq(99L), any())).thenThrow(new ResourceNotFoundException(ErrorMessage.CUSTOMER_NOT_FOUND, 99L));

        mockMvc.perform(put("/api/customers/99").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest())))
                .andExpect(status().isNotFound());
    }

    // --- DELETE /api/customers/{id} ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void delete_asAdmin_returns204() throws Exception {
        mockMvc.perform(delete("/api/customers/1").with(csrf()))
                .andExpect(status().isNoContent());
        verify(customerService).delete(1L);
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void delete_asCashier_returns403() throws Exception {
        mockMvc.perform(delete("/api/customers/1").with(csrf()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(customerService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void delete_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException(ErrorMessage.CUSTOMER_NOT_FOUND, 99L)).when(customerService).delete(99L);

        mockMvc.perform(delete("/api/customers/99").with(csrf()))
                .andExpect(status().isNotFound());
    }

    private static CreateCustomerRequest validCreateRequest() {
        CreateCustomerRequest request = new CreateCustomerRequest();
        request.setFullName("Sara Ali");
        request.setPhone("01000000000");
        request.setEmail("sara@example.com");
        return request;
    }

    private static UpdateCustomerRequest validUpdateRequest() {
        UpdateCustomerRequest request = new UpdateCustomerRequest();
        request.setFullName("Sara Ali");
        request.setPhone("01000000000");
        return request;
    }
}
