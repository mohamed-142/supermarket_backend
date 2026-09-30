package com.supermarket.category.controller;

import com.supermarket.common.security.MethodSecurityTestConfig;
import org.springframework.context.annotation.Import;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.supermarket.category.dto.request.CreateCategoryRequest;
import com.supermarket.category.dto.request.UpdateCategoryRequest;
import com.supermarket.category.dto.response.CategoryResponse;
import com.supermarket.category.service.CategoryService;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.security.CustomUserDetailsService;
import com.supermarket.common.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Pageable;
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
@WebMvcTest(value = CategoryController.class, excludeAutoConfiguration = org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class)
class CategoryControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockBean CategoryService categoryService;
    @MockBean JwtService jwtService;
    @MockBean CustomUserDetailsService userDetailsService;

    private CategoryResponse categoryResponse;

    @BeforeEach
    void setUp() {
        categoryResponse = CategoryResponse.builder()
                .id(1L)
                .nameAr("Electronics")
                .description("Electronic products")
                .build();
    }

    // --- POST /api/categories ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCategory_asAdmin_returns201() throws Exception {
        CreateCategoryRequest request = new CreateCategoryRequest();
        request.setNameAr("Electronics");
        request.setDescription("Electronic products");

        when(categoryService.create(any())).thenReturn(categoryResponse);

        mockMvc.perform(post("/api/categories")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.nameAr").value("Electronics"))
                .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void createCategory_asCashier_returns403() throws Exception {
        CreateCategoryRequest request = new CreateCategoryRequest();
        request.setNameAr("Electronics");

        mockMvc.perform(post("/api/categories")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createCategory_unauthenticated_returns401() throws Exception {
        CreateCategoryRequest request = new CreateCategoryRequest();
        request.setNameAr("Electronics");

        mockMvc.perform(post("/api/categories")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCategory_blankName_returns400() throws Exception {
        CreateCategoryRequest request = new CreateCategoryRequest();
        request.setNameAr("");

        mockMvc.perform(post("/api/categories")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.nameAr").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createCategory_duplicateName_returns409() throws Exception {
        CreateCategoryRequest request = new CreateCategoryRequest();
        request.setNameAr("Electronics");

        when(categoryService.create(any())).thenThrow(new DuplicateResourceException(ErrorMessage.CATEGORY_NAME_TAKEN, "Electronics"));

        mockMvc.perform(post("/api/categories")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    // --- GET /api/categories/{id} ---

    @Test
    @WithMockUser
    void getCategoryById_found_returns200() throws Exception {
        when(categoryService.findById(1L)).thenReturn(categoryResponse);

        mockMvc.perform(get("/api/categories/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.nameAr").value("Electronics"));
    }

    @Test
    @WithMockUser
    void getCategoryById_notFound_returns404() throws Exception {
        when(categoryService.findById(99L)).thenThrow(new ResourceNotFoundException(ErrorMessage.CATEGORY_NOT_FOUND, 99L));

        mockMvc.perform(get("/api/categories/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    // --- GET /api/categories ---

    @Test
    @WithMockUser
    void getAllCategories_returns200() throws Exception {
        PagedResponse<CategoryResponse> paged = PagedResponse.<CategoryResponse>builder()
                .items(List.of(categoryResponse))
                .meta(PagedResponse.Meta.builder().page(0).size(25).totalElements(1).totalPages(1).build())
                .build();
        when(categoryService.findAll(any(Pageable.class))).thenReturn(paged);

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items[0].nameAr").value("Electronics"));
    }

    // --- PUT /api/categories/{id} ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateCategory_asAdmin_returns200() throws Exception {
        UpdateCategoryRequest request = new UpdateCategoryRequest();
        request.setNameAr("Updated Electronics");

        CategoryResponse updated = CategoryResponse.builder()
                .id(1L)
                .nameAr("Updated Electronics")
                .build();

        when(categoryService.update(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/categories/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nameAr").value("Updated Electronics"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateCategory_notFound_returns404() throws Exception {
        UpdateCategoryRequest request = new UpdateCategoryRequest();
        request.setNameAr("Updated");

        when(categoryService.update(eq(99L), any()))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.CATEGORY_NOT_FOUND, 99L));

        mockMvc.perform(put("/api/categories/99")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    // --- DELETE /api/categories/{id} ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteCategory_asAdmin_returns204() throws Exception {
        mockMvc.perform(delete("/api/categories/1")
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteCategory_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException(ErrorMessage.CATEGORY_NOT_FOUND, 99L))
                .when(categoryService).delete(99L);

        mockMvc.perform(delete("/api/categories/99")
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }
}
