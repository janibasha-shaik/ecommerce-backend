package com.basha.ecommerce.integration;

import com.basha.ecommerce.dto.AddToCartRequest;
import com.basha.ecommerce.dto.UpdateCartItemRequest;
import com.basha.ecommerce.entity.Cart;
import com.basha.ecommerce.entity.CartItem;
import com.basha.ecommerce.entity.Product;
import com.basha.ecommerce.entity.User;
import com.basha.ecommerce.enums.Category;
import com.basha.ecommerce.enums.Role;
import com.basha.ecommerce.repository.CartItemRepository;
import com.basha.ecommerce.repository.CartRepository;
import com.basha.ecommerce.repository.ProductRepository;
import com.basha.ecommerce.repository.UserRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CartIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    private Product testProduct;
    private User testUser;

    @BeforeEach
    void setUp() {
        cartItemRepository.deleteAll();
        cartRepository.deleteAll();
        productRepository.deleteAll();
        userRepository.deleteAll();

        testUser = new User();
        testUser.setEmail("testuser@example.com");
        testUser.setPassword("password123");
        testUser.setRole(Role.USER);
        userRepository.save(testUser);

        testProduct = new Product();
        testProduct.setName("Test Product");
        testProduct.setPrice(BigDecimal.valueOf(100.00));
        testProduct.setCategory(Category.ELECTRONICS);
        testProduct.setStockQuantity(50);
        productRepository.save(testProduct);
    }

    @Test
    @WithMockUser(username = "testuser@example.com")
    void addToCartShouldAddProductSuccessfully() throws Exception {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(testProduct.getId())
                .quantity(2)
                .build();

        mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartId", notNullValue()))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.total", is(200.0)));
    }

    @Test
    @WithMockUser(username = "testuser@example.com")
    void addMultipleProductsToCartShouldWork() throws Exception {
        Product product2 = new Product();
        product2.setName("Second Product");
        product2.setPrice(BigDecimal.valueOf(150.00));
        product2.setCategory(Category.ELECTRONICS);
        product2.setStockQuantity(30);
        productRepository.save(product2);

        AddToCartRequest request1 = AddToCartRequest.builder()
                .productId(testProduct.getId())
                .quantity(1)
                .build();

        AddToCartRequest request2 = AddToCartRequest.builder()
                .productId(product2.getId())
                .quantity(1)
                .build();

        mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request1)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.total", is(250.0)));
    }

    @Test
    @WithMockUser(username = "testuser@example.com")
    void getCartDetailsShouldReturnCartSuccessfully() throws Exception {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(testProduct.getId())
                .quantity(3)
                .build();

        mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartId", notNullValue()))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.total", is(300.0)));
    }



    @Test
    @WithMockUser(username = "testuser@example.com")
    void updateCartItemShouldUpdateQuantitySuccessfully() throws Exception {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(testProduct.getId())
                .quantity(2)
                .build();

        String addResponse = mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long cartItemId = Long.valueOf(objectMapper.readTree(addResponse).get("items").get(0).get("cartItemId").asText());

        UpdateCartItemRequest updateRequest = UpdateCartItemRequest.builder()
                .quantity(5)
                .build();

        mockMvc.perform(put("/api/cart/items/{cartItemId}", cartItemId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].quantity", is(5)))
                .andExpect(jsonPath("$.total", is(500.0)));
    }

    @Test
    @WithMockUser(username = "testuser@example.com")
    void updateCartItemShouldThrowExceptionWhenItemNotFound() throws Exception {
        UpdateCartItemRequest request = UpdateCartItemRequest.builder()
                .quantity(5)
                .build();

        mockMvc.perform(put("/api/cart/items/{cartItemId}", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "testuser@example.com")
    void removeItemShouldDeleteItemFromCart() throws Exception {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(testProduct.getId())
                .quantity(2)
                .build();

        String addResponse = mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long cartItemId = Long.valueOf(objectMapper.readTree(addResponse).get("items").get(0).get("cartItemId").asText());

        mockMvc.perform(delete("/api/cart/items/{cartItemId}", cartItemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.total", is(0)));
    }

    @Test
    @WithMockUser(username = "testuser@example.com")
    void removeItemShouldThrowExceptionWhenItemNotFound() throws Exception {
        mockMvc.perform(delete("/api/cart/items/{cartItemId}", 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "testuser@example.com")
    void clearCartShouldRemoveAllItems() throws Exception {
        Product product2 = new Product();
        product2.setName("Second Product");
        product2.setPrice(BigDecimal.valueOf(150.00));
        product2.setCategory(Category.ELECTRONICS);
        product2.setStockQuantity(30);
        productRepository.save(product2);

        AddToCartRequest request1 = AddToCartRequest.builder()
                .productId(testProduct.getId())
                .quantity(1)
                .build();

        AddToCartRequest request2 = AddToCartRequest.builder()
                .productId(product2.getId())
                .quantity(1)
                .build();

        mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request1)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request2)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/cart/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.total", is(0)));
    }



    @Test
    @WithMockUser(username = "testuser@example.com")
    void addSameProductTwiceShouldUpdateQuantity() throws Exception {
        AddToCartRequest request1 = AddToCartRequest.builder()
                .productId(testProduct.getId())
                .quantity(2)
                .build();

        AddToCartRequest request2 = AddToCartRequest.builder()
                .productId(testProduct.getId())
                .quantity(3)
                .build();

        mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request1)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].quantity", is(5)))
                .andExpect(jsonPath("$.total", is(500.0)));
    }

    @Test
    @WithMockUser(username = "testuser@example.com")
    void cartPersistenceAcrossOperations() throws Exception {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(testProduct.getId())
                .quantity(1)
                .build();

        String response1 = mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long cartId1 = Long.valueOf(objectMapper.readTree(response1).get("cartId").asText());

        String response2 = mockMvc.perform(get("/api/cart"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long cartId2 = Long.valueOf(objectMapper.readTree(response2).get("cartId").asText());

        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartId", is(cartId1.intValue())))
                .andExpect(jsonPath("$.total", is(100.0)));
    }

    @Test
    @WithMockUser(username = "testuser@example.com")
    void cartTotalShouldCalculateCorrectly() throws Exception {
        Product product1 = new Product();
        product1.setName("Product 1");
        product1.setPrice(BigDecimal.valueOf(100.00));
        product1.setCategory(Category.ELECTRONICS);
        product1.setStockQuantity(50);
        productRepository.save(product1);

        Product product2 = new Product();
        product2.setName("Product 2");
        product2.setPrice(BigDecimal.valueOf(250.00));
        product2.setCategory(Category.ELECTRONICS);
        product2.setStockQuantity(50);
        productRepository.save(product2);

        AddToCartRequest request1 = AddToCartRequest.builder()
                .productId(product1.getId())
                .quantity(2)
                .build();

        AddToCartRequest request2 = AddToCartRequest.builder()
                .productId(product2.getId())
                .quantity(1)
                .build();

        mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request1)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total", is(450.0)));
    }

}
