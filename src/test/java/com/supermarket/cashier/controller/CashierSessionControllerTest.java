package com.supermarket.cashier.controller;

import com.supermarket.common.security.MethodSecurityTestConfig;
import org.springframework.context.annotation.Import;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.supermarket.cashier.dto.request.CloseSessionRequest;
import com.supermarket.cashier.dto.request.OpenSessionRequest;
import com.supermarket.cashier.dto.response.CashierSessionResponse;
import com.supermarket.cashier.entity.SessionStatus;
import com.supermarket.cashier.service.CashierSessionService;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.exception.UnauthorizedOperationException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.security.CustomUserDetailsService;
import com.supermarket.common.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(MethodSecurityTestConfig.class)
@WebMvcTest(value = CashierSessionController.class, excludeAutoConfiguration = org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class)
class CashierSessionControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockBean CashierSessionService sessionService;
    @MockBean JwtService jwtService;
    @MockBean CustomUserDetailsService userDetailsService;

    private CashierSessionResponse openResponse;

    @BeforeEach
    void setUp() {
        openResponse = CashierSessionResponse.builder()
                .id(1L).employeeId(1L).employeeUsername("cashier1")
                .openingCash(new BigDecimal("200.00")).status(SessionStatus.OPEN)
                .build();
    }

    @Test
    @WithMockUser(username = "cashier1", roles = "CASHIER")
    void openSession_success_returns201() throws Exception {
        OpenSessionRequest request = new OpenSessionRequest();
        request.setOpeningCash(new BigDecimal("200.00"));

        when(sessionService.openSession(eq("cashier1"), any())).thenReturn(openResponse);

        mockMvc.perform(post("/api/sessions/open")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("OPEN"));
    }

    @Test
    @WithMockUser(username = "cashier1", roles = "CASHIER")
    void openSession_alreadyOpen_returns400() throws Exception {
        OpenSessionRequest request = new OpenSessionRequest();
        request.setOpeningCash(new BigDecimal("100.00"));

        when(sessionService.openSession(any(), any()))
                .thenThrow(new BusinessValidationException(ErrorMessage.SESSION_ALREADY_OPEN));

        mockMvc.perform(post("/api/sessions/open")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void openSession_unauthenticated_returns401() throws Exception {
        mockMvc.perform(post("/api/sessions/open")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "cashier1", roles = "CASHIER")
    void closeSession_success_returns200() throws Exception {
        CloseSessionRequest request = new CloseSessionRequest();
        request.setClosingCash(new BigDecimal("350.00"));

        CashierSessionResponse closedResponse = CashierSessionResponse.builder()
                .id(1L).status(SessionStatus.CLOSED)
                .closingCash(new BigDecimal("350.00"))
                .expectedClosingCash(new BigDecimal("350.00"))
                .build();

        when(sessionService.closeSession(eq(1L), eq("cashier1"), any())).thenReturn(closedResponse);

        mockMvc.perform(post("/api/sessions/1/close")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.expectedClosingCash").value(350.00));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void closeSession_alreadyClosed_returns400() throws Exception {
        CloseSessionRequest request = new CloseSessionRequest();
        request.setClosingCash(new BigDecimal("100.00"));

        when(sessionService.closeSession(eq(1L), any(), any()))
                .thenThrow(new BusinessValidationException(ErrorMessage.SESSION_ALREADY_CLOSED));

        mockMvc.perform(post("/api/sessions/1/close")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "cashier2", roles = "CASHIER")
    void closeSession_notOwner_returns403() throws Exception {
        CloseSessionRequest request = new CloseSessionRequest();
        request.setClosingCash(new BigDecimal("100.00"));

        when(sessionService.closeSession(eq(1L), eq("cashier2"), any()))
                .thenThrow(new UnauthorizedOperationException(ErrorMessage.SESSION_NOT_OWNER));

        mockMvc.perform(post("/api/sessions/1/close")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("You can only close your own session. Ask an administrator to close this one"));
    }

    @Test
    @WithMockUser(username = "cashier1", roles = "CASHIER")
    void closeSession_missingClosingCash_returns400() throws Exception {
        mockMvc.perform(post("/api/sessions/1/close")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(sessionService);
    }

    @Test
    @WithMockUser(username = "cashier1", roles = "CASHIER")
    void closeSession_notFound_returns404() throws Exception {
        CloseSessionRequest request = new CloseSessionRequest();
        request.setClosingCash(new BigDecimal("100.00"));

        when(sessionService.closeSession(eq(99L), any(), any()))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.SESSION_NOT_FOUND, 99L));

        mockMvc.perform(post("/api/sessions/99/close")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "cashier1", roles = "CASHIER")
    void getActiveSession_returns200() throws Exception {
        when(sessionService.findActiveSession("cashier1")).thenReturn(openResponse);

        mockMvc.perform(get("/api/sessions/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OPEN"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllSessions_asAdmin_returns200WithPagedStructure() throws Exception {
        PagedResponse<CashierSessionResponse> paged = PagedResponse.<CashierSessionResponse>builder()
                .items(List.of(openResponse))
                .meta(PagedResponse.Meta.builder().page(0).size(25).totalElements(1).totalPages(1).build())
                .build();
        when(sessionService.findAll(any())).thenReturn(paged);

        mockMvc.perform(get("/api/sessions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].employeeUsername").value("cashier1"))
                .andExpect(jsonPath("$.data.meta.totalElements").value(1));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void getAllSessions_asCashier_returns403() throws Exception {
        mockMvc.perform(get("/api/sessions"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    void getSessionById_notFound_returns404() throws Exception {
        when(sessionService.findById(99L))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.SESSION_NOT_FOUND, 99L));

        mockMvc.perform(get("/api/sessions/99"))
                .andExpect(status().isNotFound());
    }
}
