package com.supermarket.customer.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.security.CustomUserDetailsService;
import com.supermarket.common.security.JwtService;
import com.supermarket.common.security.MethodSecurityTestConfig;
import com.supermarket.customer.dto.request.CreateCustomerAddressRequest;
import com.supermarket.customer.dto.request.UpdateCustomerAddressRequest;
import com.supermarket.customer.dto.response.CustomerAddressResponse;
import com.supermarket.customer.service.CustomerAddressService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(MethodSecurityTestConfig.class)
@WebMvcTest(value = CustomerAddressController.class, excludeAutoConfiguration = org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class)
class CustomerAddressControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockBean CustomerAddressService addressService;
    @MockBean JwtService jwtService;
    @MockBean CustomUserDetailsService userDetailsService;

    private CustomerAddressResponse addressResponse;

    @BeforeEach
    void setUp() {
        addressResponse = new CustomerAddressResponse();
        addressResponse.setId(5L);
        addressResponse.setCustomerId(1L);
        addressResponse.setLabel("Home");
        addressResponse.setCity("Cairo");
        addressResponse.setIsDefault(true);
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void create_returns201() throws Exception {
        when(addressService.create(eq(1L), any())).thenReturn(addressResponse);

        mockMvc.perform(post("/api/customers/1/addresses").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.isDefault").value(true));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void create_missingCityAndLabel_returns400() throws Exception {
        CreateCustomerAddressRequest request = validCreateRequest();
        request.setCity(null);
        request.setLabel("");

        mockMvc.perform(post("/api/customers/1/addresses").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.city").exists())
                .andExpect(jsonPath("$.data.label").exists());
        verifyNoInteractions(addressService);
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void create_customerNotFound_returns404() throws Exception {
        when(addressService.create(eq(99L), any())).thenThrow(new ResourceNotFoundException(ErrorMessage.CUSTOMER_NOT_FOUND, 99L));

        mockMvc.perform(post("/api/customers/99/addresses").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void findById_returns200() throws Exception {
        when(addressService.findById(1L, 5L)).thenReturn(addressResponse);

        mockMvc.perform(get("/api/customers/1/addresses/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("Home"));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void findById_notFound_returns404() throws Exception {
        when(addressService.findById(1L, 99L)).thenThrow(new ResourceNotFoundException(ErrorMessage.ADDRESS_NOT_FOUND, 99L));

        mockMvc.perform(get("/api/customers/1/addresses/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void findAll_returns200() throws Exception {
        when(addressService.findAllByCustomer(1L)).thenReturn(List.of(addressResponse));

        mockMvc.perform(get("/api/customers/1/addresses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].city").value("Cairo"));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void update_returns200() throws Exception {
        when(addressService.update(eq(1L), eq(5L), any())).thenReturn(addressResponse);

        mockMvc.perform(put("/api/customers/1/addresses/5").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdateRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Address updated successfully"));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void update_blankAddressLine_returns400() throws Exception {
        UpdateCustomerAddressRequest request = validUpdateRequest();
        request.setAddressLine(" ");

        mockMvc.perform(put("/api/customers/1/addresses/5").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.addressLine").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void delete_asAdmin_returns204() throws Exception {
        mockMvc.perform(delete("/api/customers/1/addresses/5").with(csrf()))
                .andExpect(status().isNoContent());
        verify(addressService).delete(1L, 5L);
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void delete_asCashier_returns403() throws Exception {
        mockMvc.perform(delete("/api/customers/1/addresses/5").with(csrf()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(addressService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void delete_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException(ErrorMessage.ADDRESS_NOT_FOUND, 99L)).when(addressService).delete(1L, 99L);

        mockMvc.perform(delete("/api/customers/1/addresses/99").with(csrf()))
                .andExpect(status().isNotFound());
    }

    private static CreateCustomerAddressRequest validCreateRequest() {
        CreateCustomerAddressRequest request = new CreateCustomerAddressRequest();
        request.setLabel("Home");
        request.setAddressLine("1 Nile St");
        request.setCity("Cairo");
        request.setIsDefault(true);
        return request;
    }

    private static UpdateCustomerAddressRequest validUpdateRequest() {
        UpdateCustomerAddressRequest request = new UpdateCustomerAddressRequest();
        request.setLabel("Work");
        request.setAddressLine("2 Nile St");
        request.setCity("Giza");
        return request;
    }
}
