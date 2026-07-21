package com.basha.ecommerce.controller;

import com.basha.ecommerce.dto.AddToCartRequest;
import com.basha.ecommerce.dto.CartItemResponse;
import com.basha.ecommerce.dto.CartResponse;
import com.basha.ecommerce.dto.UpdateCartItemRequest;
import com.basha.ecommerce.exception.CartNotFoundException;
import com.basha.ecommerce.exception.EmptyCartException;
import com.basha.ecommerce.exception.ItemNotFoundException;
import com.basha.ecommerce.security.CustomUserDetailsService;
import com.basha.ecommerce.security.JwtAuthenticationFilter;
import com.basha.ecommerce.security.JwtService;
import com.basha.ecommerce.service.CartService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CartController.class)
@AutoConfigureMockMvc(addFilters = false)
class CartControllerTest {

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private CartService cartService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void addProductToCartShouldReturnCartResponseSuccessfully() throws Exception {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(1L)
                .quantity(2)
                .build();

        CartItemResponse cartItem = CartItemResponse.builder()
                .cartItemId(1L)
                .productId(1L)
                .quantity(2)
                .unitPrice(BigDecimal.valueOf(100.00))
                .productName("Test Product")
                .subTotal(BigDecimal.valueOf(200.00))
                .build();

        CartResponse cartResponse = CartResponse.builder()
                .cartId(1L)
                .items(List.of(cartItem))
                .total(BigDecimal.valueOf(200.00))
                .build();

        when(cartService.addToCart(any(AddToCartRequest.class))).thenReturn(cartResponse);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/cart")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartId").value(1L))
                .andExpect(jsonPath("$.items[0].productId").value(1L))
                .andExpect(jsonPath("$.total").value(200.00));

        verify(cartService).addToCart(any(AddToCartRequest.class));
    }

    @Test
    void addProductToCartShouldReturn400WhenQuantityIsZero() throws Exception {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(1L)
                .quantity(0)
                .build();

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/cart")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }

    @Test
    void addProductToCartShouldReturn400WhenQuantityIsNegative() throws Exception {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(1L)
                .quantity(-5)
                .build();

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/cart")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }

    @Test
    void addProductToCartShouldReturn400WhenProductIdIsNull() throws Exception {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(null)
                .quantity(2)
                .build();

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/cart")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }

    @Test
    void getCartShouldReturnCartResponseSuccessfully() throws Exception {
        CartItemResponse cartItem = CartItemResponse.builder()
                .cartItemId(1L)
                .productId(1L)
                .quantity(2)
                .unitPrice(BigDecimal.valueOf(100.00))
                .productName("Test Product")
                .subTotal(BigDecimal.valueOf(200.00))
                .build();

        CartResponse cartResponse = CartResponse.builder()
                .cartId(1L)
                .items(List.of(cartItem))
                .total(BigDecimal.valueOf(200.00))
                .build();

        when(cartService.getCartDetails()).thenReturn(cartResponse);

        mockMvc.perform(get("/api/cart")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartId").value(1L))
                .andExpect(jsonPath("$.items[0].cartItemId").value(1L))
                .andExpect(jsonPath("$.total").value(200.00));

        verify(cartService).getCartDetails();
    }

    @Test
    void getCartShouldThrowExceptionWhenCartNotFound() throws Exception {
        when(cartService.getCartDetails()).thenThrow(new CartNotFoundException("Cart not found"));

        mockMvc.perform(get("/api/cart")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        verify(cartService).getCartDetails();
    }

    @Test
    void updateProductInCartShouldReturnUpdatedCartSuccessfully() throws Exception {
        UpdateCartItemRequest request = UpdateCartItemRequest.builder()
                .quantity(5)
                .build();

        CartItemResponse cartItem = CartItemResponse.builder()
                .cartItemId(1L)
                .productId(1L)
                .quantity(5)
                .unitPrice(BigDecimal.valueOf(100.00))
                .productName("Test Product")
                .subTotal(BigDecimal.valueOf(500.00))
                .build();

        CartResponse cartResponse = CartResponse.builder()
                .cartId(1L)
                .items(List.of(cartItem))
                .total(BigDecimal.valueOf(500.00))
                .build();

        when(cartService.updateCartItem(eq(1L), any(UpdateCartItemRequest.class))).thenReturn(cartResponse);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(put("/api/cart/items/{cartItemId}", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(5))
                .andExpect(jsonPath("$.total").value(500.00));

        verify(cartService).updateCartItem(eq(1L), any(UpdateCartItemRequest.class));
    }

    @Test
    void updateProductInCartShouldReturn400WhenQuantityIsZero() throws Exception {
        UpdateCartItemRequest request = UpdateCartItemRequest.builder()
                .quantity(0)
                .build();

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(put("/api/cart/items/{cartItemId}", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }

    @Test
    void updateProductInCartShouldThrowExceptionWhenItemNotFound() throws Exception {
        UpdateCartItemRequest request = UpdateCartItemRequest.builder()
                .quantity(5)
                .build();

        when(cartService.updateCartItem(eq(999L), any(UpdateCartItemRequest.class)))
                .thenThrow(new ItemNotFoundException("Cart item not found"));

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(put("/api/cart/items/{cartItemId}", 999L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isNotFound());

        verify(cartService).updateCartItem(eq(999L), any(UpdateCartItemRequest.class));
    }

    @Test
    void deleteCartItemShouldReturnUpdatedCartSuccessfully() throws Exception {
        CartResponse cartResponse = CartResponse.builder()
                .cartId(1L)
                .items(List.of())
                .total(BigDecimal.valueOf(0.00))
                .build();

        when(cartService.removeItem(eq(1L))).thenReturn(cartResponse);

        mockMvc.perform(delete("/api/cart/items/{cartItemId}", 1L)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0.00));

        verify(cartService).removeItem(eq(1L));
    }

    @Test
    void deleteCartItemShouldThrowExceptionWhenItemNotFound() throws Exception {
        when(cartService.removeItem(eq(999L)))
                .thenThrow(new ItemNotFoundException("Cart item not found"));

        mockMvc.perform(delete("/api/cart/items/{cartItemId}", 999L)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        verify(cartService).removeItem(eq(999L));
    }

    @Test
    void deleteAllCartItemsShouldReturnEmptyCart() throws Exception {
        CartResponse cartResponse = CartResponse.builder()
                .cartId(1L)
                .items(List.of())
                .total(BigDecimal.valueOf(0.00))
                .build();

        when(cartService.clearCart()).thenReturn(cartResponse);

        mockMvc.perform(delete("/api/cart/items")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.total").value(0.00));

        verify(cartService).clearCart();
    }

    @Test
    void deleteAllCartItemsShouldThrowExceptionWhenCartIsEmpty() throws Exception {
        when(cartService.clearCart())
                .thenThrow(new EmptyCartException("Cart is already empty"));

        mockMvc.perform(delete("/api/cart/items")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verify(cartService).clearCart();
    }

    @Test
    void addProductToCartShouldHandleMultipleItems() throws Exception {
        AddToCartRequest request = AddToCartRequest.builder()
                .productId(2L)
                .quantity(3)
                .build();

        CartItemResponse cartItem1 = CartItemResponse.builder()
                .cartItemId(1L)
                .productId(1L)
                .quantity(2)
                .unitPrice(BigDecimal.valueOf(100.00))
                .productName("Product 1")
                .subTotal(BigDecimal.valueOf(200.00))
                .build();

        CartItemResponse cartItem2 = CartItemResponse.builder()
                .cartItemId(2L)
                .productId(2L)
                .quantity(3)
                .unitPrice(BigDecimal.valueOf(150.00))
                .productName("Product 2")
                .subTotal(BigDecimal.valueOf(450.00))
                .build();

        CartResponse cartResponse = CartResponse.builder()
                .cartId(1L)
                .items(List.of(cartItem1, cartItem2))
                .total(BigDecimal.valueOf(650.00))
                .build();

        when(cartService.addToCart(any(AddToCartRequest.class))).thenReturn(cartResponse);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/cart")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.total").value(650.00));

        verify(cartService).addToCart(any(AddToCartRequest.class));
    }
}
