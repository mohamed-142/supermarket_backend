package com.supermarket.product.controller;

import com.supermarket.common.security.MethodSecurityTestConfig;
import org.springframework.context.annotation.Import;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.security.CustomUserDetailsService;
import com.supermarket.common.security.JwtService;
import com.supermarket.product.dto.request.CreateProductRequest;
import com.supermarket.product.dto.request.UpdateProductRequest;
import com.supermarket.product.dto.response.ProductResponse;
import com.supermarket.product.entity.UnitOfMeasure;
import com.supermarket.product.service.ProductService;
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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(MethodSecurityTestConfig.class)
@WebMvcTest(value = ProductController.class, excludeAutoConfiguration = org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class)
class ProductControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockBean ProductService productService;
    @MockBean JwtService jwtService;
    @MockBean CustomUserDetailsService userDetailsService;

    private ProductResponse productResponse;
    private CreateProductRequest validCreateRequest;

    @BeforeEach
    void setUp() {
        productResponse = ProductResponse.builder()
                .id(1L)
                .sku("SKU-001")
                .nameAr("Laptop")
                .sellingPrice(new BigDecimal("999.99"))
                .costPrice(new BigDecimal("750.00"))
                .stockQuantity(new BigDecimal("10"))
                .minimumStockLevel(new BigDecimal("2"))
                .unitOfMeasure(UnitOfMeasure.PIECE)
                .categoryId(1L)
                .categoryNameAr("Electronics")
                .isActive(true)
                .build();

        validCreateRequest = new CreateProductRequest();
        validCreateRequest.setSku("SKU-001");
        validCreateRequest.setNameAr("Laptop");
        validCreateRequest.setSellingPrice(new BigDecimal("999.99"));
        validCreateRequest.setCostPrice(new BigDecimal("750.00"));
        validCreateRequest.setStockQuantity(new BigDecimal("10"));
        validCreateRequest.setMinimumStockLevel(new BigDecimal("2"));
        validCreateRequest.setUnitOfMeasure(UnitOfMeasure.PIECE);
        validCreateRequest.setCategoryId(1L);
    }

    // --- POST /api/products ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProduct_asAdmin_returns201() throws Exception {
        when(productService.create(any())).thenReturn(productResponse);

        mockMvc.perform(post("/api/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.sku").value("SKU-001"))
                .andExpect(jsonPath("$.data.categoryId").value(1));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void createProduct_asCashier_returns403() throws Exception {
        mockMvc.perform(post("/api/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createProduct_unauthenticated_returns401() throws Exception {
        mockMvc.perform(post("/api/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProduct_blankSku_returns400() throws Exception {
        validCreateRequest.setSku("");

        mockMvc.perform(post("/api/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.sku").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProduct_negativeSku_returns400() throws Exception {
        validCreateRequest.setSellingPrice(new BigDecimal("-1.00"));

        mockMvc.perform(post("/api/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProduct_duplicateSku_returns409() throws Exception {
        when(productService.create(any()))
                .thenThrow(new DuplicateResourceException(ErrorMessage.PRODUCT_SKU_TAKEN, "SKU-001"));

        mockMvc.perform(post("/api/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validCreateRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    // --- GET /api/products/{id} ---

    @Test
    @WithMockUser
    void getProductById_found_returns200() throws Exception {
        when(productService.findById(1L)).thenReturn(productResponse);

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.sku").value("SKU-001"))
                .andExpect(jsonPath("$.data.isActive").value(true));
    }

    @Test
    @WithMockUser
    void getProductById_notFound_returns404() throws Exception {
        when(productService.findById(99L))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.PRODUCT_NOT_FOUND, 99L));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    // --- GET /api/products ---

    @Test
    @WithMockUser
    void getAllProducts_returns200WithPagedStructure() throws Exception {
        PagedResponse<ProductResponse> paged = PagedResponse.<ProductResponse>builder()
                .items(List.of(productResponse))
                .meta(PagedResponse.Meta.builder().page(0).size(25).totalElements(1).totalPages(1).build())
                .build();
        when(productService.findAll(any(), any(), any(), any())).thenReturn(paged);

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].sku").value("SKU-001"))
                .andExpect(jsonPath("$.data.meta.totalElements").value(1))
                .andExpect(jsonPath("$.data.meta.page").value(0));
    }

    @Test
    @WithMockUser
    void getAllProducts_withSearchAndCategory_returns200() throws Exception {
        PagedResponse<ProductResponse> paged = PagedResponse.<ProductResponse>builder()
                .items(List.of(productResponse))
                .meta(PagedResponse.Meta.builder().page(0).size(10).totalElements(1).totalPages(1).build())
                .build();
        when(productService.findAll(any(), any(), any(), any())).thenReturn(paged);

        mockMvc.perform(get("/api/products?search=laptop&categoryId=1&activeOnly=true&page=0&size=10&sort=nameAr,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.meta.size").value(10));
    }

    // --- PUT /api/products/{id} ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateProduct_asAdmin_returns200() throws Exception {
        UpdateProductRequest request = new UpdateProductRequest();
        request.setSku("SKU-001");
        request.setNameAr("Updated Laptop");
        request.setSellingPrice(new BigDecimal("1099.99"));
        request.setCostPrice(new BigDecimal("800.00"));
        request.setStockQuantity(new BigDecimal("8"));
        request.setMinimumStockLevel(new BigDecimal("2"));
        request.setUnitOfMeasure(UnitOfMeasure.PIECE);
        request.setCategoryId(1L);
        request.setIsActive(true);

        ProductResponse updated = ProductResponse.builder()
                .id(1L).sku("SKU-001").nameAr("Updated Laptop").isActive(true).build();

        when(productService.update(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/products/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nameAr").value("Updated Laptop"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateProduct_notFound_returns404() throws Exception {
        UpdateProductRequest request = new UpdateProductRequest();
        request.setSku("SKU-001");
        request.setNameAr("Updated");
        request.setSellingPrice(new BigDecimal("100.00"));
        request.setCostPrice(new BigDecimal("50.00"));
        request.setStockQuantity(new BigDecimal("5"));
        request.setMinimumStockLevel(new BigDecimal("1"));
        request.setUnitOfMeasure(UnitOfMeasure.PIECE);
        request.setCategoryId(1L);
        request.setIsActive(true);

        when(productService.update(eq(99L), any()))
                .thenThrow(new ResourceNotFoundException(ErrorMessage.PRODUCT_NOT_FOUND, 99L));

        mockMvc.perform(put("/api/products/99")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    // --- DELETE /api/products/{id} ---

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteProduct_asAdmin_returns204() throws Exception {
        mockMvc.perform(delete("/api/products/1")
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteProduct_notFound_returns404() throws Exception {
        doThrow(new ResourceNotFoundException(ErrorMessage.PRODUCT_NOT_FOUND, 99L))
                .when(productService).delete(99L);

        mockMvc.perform(delete("/api/products/99")
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }
}
