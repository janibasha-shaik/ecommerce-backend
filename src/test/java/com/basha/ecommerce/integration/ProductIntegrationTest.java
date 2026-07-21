package com.basha.ecommerce.integration;

import com.basha.ecommerce.dto.ProductRequest;
import com.basha.ecommerce.entity.Product;
import com.basha.ecommerce.enums.Category;
import com.basha.ecommerce.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProductIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
    }
    private Product createProduct(
            String name,
            BigDecimal price,
            Category category,
            int stock) {

        Product product = new Product();
        product.setName(name);
        product.setPrice(price);
        product.setCategory(category);
        product.setStockQuantity(stock);

        return product;
    }
    private ProductRequest createProductRequest(
            String name,
            String description,
            BigDecimal price,
            Category category,
            int stock) {

        return ProductRequest.builder()
                .name(name)
                .description(description)
                .price(price)
                .category(category)
                .stockQuantity(stock)
                .build();
    }
    @Test
    @WithMockUser(roles = "ADMIN")
    void createProductShouldSaveProductSuccessfully() throws Exception {
        ProductRequest request = createProductRequest(
                "Laptop",
                "Gaming Laptop",
                BigDecimal.valueOf(50000),
                Category.ELECTRONICS,
                10);

        String requestJson = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Laptop"))
                .andExpect(jsonPath("$.description").value("Gaming Laptop"))
                .andExpect(jsonPath("$.price").value(50000))
                .andExpect(jsonPath("$.category").value("ELECTRONICS"))
                .andExpect(jsonPath("$.stockQuantity").value(10));

        assertEquals(1, productRepository.count());
        Product savedProduct = productRepository.findAll().stream().findFirst().orElse(null);
        assertNotNull(savedProduct);
        assertEquals("Laptop", savedProduct.getName());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createMultipleProductsShouldSaveAllSuccessfully() throws Exception {
        ProductRequest req1 = createProductRequest(
                "Laptop",
                "Gaming Laptop",
                BigDecimal.valueOf(50000),
                Category.ELECTRONICS,
                10);

        ProductRequest req2 = createProductRequest(
                "Laptop",
                "Gaming Laptop",
                BigDecimal.valueOf(50000),
                Category.ELECTRONICS,
                10);

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req2)))
                .andExpect(status().isOk());

        assertEquals(2, productRepository.count());
    }

    @Test
    @WithMockUser(roles = "ADMIN", username = "admin")
    void getProductByIdShouldReturnProductSuccessfully() throws Exception {

        Product product = createProduct("Mouse", BigDecimal.valueOf(500), Category.ELECTRONICS, 20);


        Product savedProduct = productRepository.save(product);

        mockMvc.perform(get("/api/products/{id}", savedProduct.getId())
                .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedProduct.getId()))
                .andExpect(jsonPath("$.name").value("Mouse"))
                .andExpect(jsonPath("$.price").value(500))
                .andExpect(jsonPath("$.category").value("ELECTRONICS"))
                .andExpect(jsonPath("$.stockQuantity").value(20));
    }

    @Test
    @WithMockUser(roles = "USER")
    void getProductByIdShouldThrowExceptionWhenProductNotFound() throws Exception {
        mockMvc.perform(get("/api/products/{id}", 999L)
                .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "USER")
    void getAllProductsShouldReturnPageOfProducts() throws Exception {
        Product product1 = createProduct("Keyboard", BigDecimal.valueOf(2000), Category.ELECTRONICS, 30);


        Product product2 = createProduct("Monitor", BigDecimal.valueOf(15000), Category.ELECTRONICS, 15);


        productRepository.save(product1);
        productRepository.save(product2);

        mockMvc.perform(get("/api/products")
                .param("page", "0")
                .param("size", "10")
                .param("sortBy", "id")
                .param("sortDir", "asc")
                .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].name", containsInAnyOrder("Keyboard", "Monitor")))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    @WithMockUser(roles = "USER")
    void getAllProductsShouldReturnPageWithPagination() throws Exception {
        for (int i = 0; i < 15; i++) {
            Product product = createProduct("Product " + i, BigDecimal.valueOf(1000 * (i + 1)), Category.ELECTRONICS, 10);
            productRepository.save(product);
        }

        mockMvc.perform(get("/api/products")
                .param("page", "0")
                .param("size", "10")
                .param("sortBy", "id")
                .param("sortDir", "asc")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(10)))
                .andExpect(jsonPath("$.totalElements").value(15));

        mockMvc.perform(get("/api/products")
                .param("page", "1")
                .param("size", "10")
                .param("sortBy", "id")
                .param("sortDir", "asc")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(5)));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateProductShouldUpdateProductSuccessfully() throws Exception {
        Product product = createProduct("Original Name", BigDecimal.valueOf(1000), Category.ELECTRONICS, 10);


        Product savedProduct = productRepository.save(product);

        ProductRequest updateRequest = createProductRequest("Updated Name", "Updated description", BigDecimal.valueOf(1500), Category.ELECTRONICS, 20);


        mockMvc.perform(put("/api/products/{id}", savedProduct.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedProduct.getId()))
                .andExpect(jsonPath("$.name").value("Updated Name"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.price").value(1500))
                .andExpect(jsonPath("$.stockQuantity").value(20));

        Product updatedProduct = productRepository.findById(savedProduct.getId()).orElse(null);
        assertNotNull(updatedProduct);
        assertEquals("Updated Name", updatedProduct.getName());
        assertEquals(BigDecimal.valueOf(1500), updatedProduct.getPrice());
        assertEquals(20, updatedProduct.getStockQuantity());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateProductShouldThrowExceptionWhenProductNotFound() throws Exception {
        ProductRequest request = createProductRequest("Test","test request",BigDecimal.valueOf(1000),Category.ELECTRONICS,10);
        mockMvc.perform(put("/api/products/{id}", 999L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteProductShouldRemoveProductSuccessfully() throws Exception {
        Product product = createProduct("To Delete", BigDecimal.valueOf(1000), Category.ELECTRONICS, 10);
        Product savedProduct = productRepository.save(product);
        assertEquals(1, productRepository.count());

        mockMvc.perform(delete("/api/products/{id}", savedProduct.getId())
                .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isNoContent());

        assertEquals(0, productRepository.count());
        assertTrue(productRepository.findById(savedProduct.getId()).isEmpty());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteProductShouldThrowExceptionWhenProductNotFound() throws Exception {
        mockMvc.perform(delete("/api/products/{id}", 999L)
                .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "USER")
    void getAllProductsShouldBeSortableByPrice() throws Exception {
        Product product1 = createProduct("Expensive", BigDecimal.valueOf(10000), Category.ELECTRONICS, 10);


        Product product2 = createProduct("Cheap", BigDecimal.valueOf(100), Category.ELECTRONICS, 20);


        productRepository.save(product1);
        productRepository.save(product2);

        mockMvc.perform(get("/api/products")
                .param("page", "0")
                .param("size", "10")
                .param("sortBy", "price")
                .param("sortDir", "asc")
                .contentType(MediaType.APPLICATION_JSON))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].name").value("Cheap"))
                .andExpect(jsonPath("$.content[1].name").value("Expensive"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void getAllProductsShouldReturnProductsByCategory() throws Exception {
        Product electronics = createProduct("Laptop", BigDecimal.valueOf(50000), Category.ELECTRONICS, 10);


        Product book = createProduct("Java Book", BigDecimal.valueOf(500), Category.BOOKS, 100);


        productRepository.save(electronics);
        productRepository.save(book);

        mockMvc.perform(get("/api/products")
                .param("page", "0")
                .param("size", "10")
                .param("sortBy", "id")
                .param("sortDir", "asc")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(2));

        assertEquals(2, productRepository.count());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createProductShouldPreserveAllFields() throws Exception {
        ProductRequest request = createProductRequest("Complete Product","Full description here",BigDecimal.valueOf(5000),Category.FASHION,100);


        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Complete Product"))
                .andExpect(jsonPath("$.description").value("Full description here"))
                .andExpect(jsonPath("$.price").value(5000))
                .andExpect(jsonPath("$.category").value("FASHION"))
                .andExpect(jsonPath("$.stockQuantity").value(100));

        Product saved = productRepository.findAll().stream().findFirst().orElse(null);
        assertNotNull(saved);
        assertEquals("Complete Product", saved.getName());
        assertEquals("Full description here", saved.getDescription());
        assertEquals(BigDecimal.valueOf(5000), saved.getPrice());
        assertEquals(Category.FASHION, saved.getCategory());
        assertEquals(100, saved.getStockQuantity());
    }
}
