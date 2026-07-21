package com.basha.ecommerce.controller;

import com.basha.ecommerce.dto.ProductRequest;
import com.basha.ecommerce.dto.ProductResponse;
import com.basha.ecommerce.enums.Category;
import com.basha.ecommerce.exception.ProductNotFoundException;
import com.basha.ecommerce.security.CustomUserDetailsService;
import com.basha.ecommerce.security.JwtAuthenticationFilter;
import com.basha.ecommerce.security.JwtService;
import com.basha.ecommerce.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;


import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProductControllerTest {
    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;
    @MockitoBean
    ProductService productService;
    @Autowired
    ObjectMapper objectMapper;
    @Autowired
    MockMvc mockMvc;


    @Test
    void createProductShouldReturnCreatedProductSuccessfully() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("Laptop");
        request.setPrice(BigDecimal.valueOf(50000));
        request.setStockQuantity(10);
        request.setCategory(Category.ELECTRONICS);

        ProductResponse response = ProductResponse.builder()
                .id(1L)
                .name("Laptop")
                .price(BigDecimal.valueOf(50000))
                .stockQuantity(10)
                .category(Category.ELECTRONICS)
                .build();

            when(productService.createProduct(any(ProductRequest.class))).thenReturn(response);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Laptop"));

    }

    @Test
    void shouldReturn400WhenNameIsBlank() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName(""); // Blank name
        request.setPrice(BigDecimal.valueOf(50000));
        request.setStockQuantity(10);
        request.setCategory(Category.ELECTRONICS);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
   void shouldReturn400WhenPriceIsNegative() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("test");
        request.setPrice(BigDecimal.valueOf(-50000)); // Negative price
        request.setStockQuantity(10);
        request.setCategory(Category.ELECTRONICS);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }
    @Test
   void shouldReturn400WhenStockQuantityIsNegative() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("test");
        request.setPrice(BigDecimal.valueOf(50000));
        request.setStockQuantity(-10); // Negative stock quantity
        request.setCategory(Category.ELECTRONICS);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
   }
   @Test
   void shouldReturn400WhenCategoryIsNull() throws Exception {
       ProductRequest request = new ProductRequest();
       request.setName("test");
       request.setPrice(BigDecimal.valueOf(50000)); // Negative price
       request.setStockQuantity(10);
       request.setCategory(null); // Null category

       String json = objectMapper.writeValueAsString(request);

       mockMvc.perform(post("/api/products")
                       .contentType(MediaType.APPLICATION_JSON)
                       .content(json))
               .andExpect(status().isBadRequest());

       verifyNoInteractions(productService);

   }

    @Test
    void getProductByIdShouldReturnProductSuccessfully() throws Exception {
        ProductResponse response = ProductResponse.builder()
                .id(1L)
                .name("Laptop")
                .price(BigDecimal.valueOf(50000))
                .stockQuantity(10)
                .category(Category.ELECTRONICS)
                .build();

        when(productService.getProductById(1L)).thenReturn(response);


        mockMvc.perform(get("/api/products/{id}",1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("Laptop"));


        verify(productService).getProductById(1L);
    }

    @Test
    void getAllProductsShouldReturnPageOfProducts() throws Exception {
        ProductResponse response = ProductResponse.builder()
                .id(1L)
                .name("Laptop")
                .price(BigDecimal.valueOf(50000))
                .stockQuantity(10)
                .category(Category.ELECTRONICS)
                .build();

        Page<ProductResponse> page =
                new PageImpl<>(List.of(response));

        when(productService.getAllProducts(0, 10, "id", "asc")).thenReturn(page);

        mockMvc.perform(get("/api/products")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sortBy", "id")
                        .param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1L))
                .andExpect(jsonPath("$.content[0].name").value("Laptop"));

        verify(productService).getAllProducts(0, 10, "id", "asc");
    }

    @Test
    void updateProductShouldUpdateProductSuccessfully() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("Updated Laptop");
        request.setPrice(BigDecimal.valueOf(55000));
        request.setStockQuantity(15);
        request.setCategory(Category.ELECTRONICS);

        ProductResponse response = ProductResponse.builder()
                .id(1L)
                .name("Updated Laptop")
                .price(BigDecimal.valueOf(55000))
                .stockQuantity(15)
                .category(Category.ELECTRONICS)
                .build();

        when(productService.updateProduct(eq(1L), any(ProductRequest.class))).thenReturn(response);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(put("/api/products/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Laptop"))
                .andExpect(jsonPath("$.price").value(55000));

        verify(productService).updateProduct(eq(1L), any(ProductRequest.class));
    }

    @Test
    void deleteProductShouldDeleteProductSuccessfully() throws Exception {
        doNothing().when(productService).deleteProduct(eq(1L));

        mockMvc.perform(delete("/api/products/{id}", 1L))
                .andExpect(status().isNoContent());

        verify(productService).deleteProduct(eq(1L));
    }
    @Test
    void getProductByIdShouldThrowExceptionWhenProductNotFound() throws Exception {
        when(productService.getProductById(999L)).thenThrow(new ProductNotFoundException("Product not found"));

        mockMvc.perform(get("/api/products/{id}", 999L))
                .andExpect(status().isNotFound());

        verify(productService).getProductById(999L);
    }

    @Test
    void updateProductShouldThrowExceptionWhenProductNotFound() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("Updated Laptop");
        request.setPrice(BigDecimal.valueOf(55000));
        request.setStockQuantity(15);
        request.setCategory(Category.ELECTRONICS);

        when(productService.updateProduct(eq(999L), any(ProductRequest.class))).thenThrow(new ProductNotFoundException("Product not found"));

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(put("/api/products/{id}", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNotFound());

        verify(productService).updateProduct(eq(999L), any(ProductRequest.class));
    }

    @Test
    void deleteProductShouldThrowExceptionWhenProductNotFound() throws Exception {
        doThrow(new ProductNotFoundException("Product not found")).when(productService).deleteProduct(999L);

        mockMvc.perform(delete("/api/products/{id}", 999L))
                .andExpect(status().isNotFound());

        verify(productService).deleteProduct(999L);
    }
}