package com.basha.ecommerce.controller;

import com.basha.ecommerce.dto.AdminOrderResponse;
import com.basha.ecommerce.dto.OrderItemResponse;
import com.basha.ecommerce.dto.OrderStatusChangeRequest;
import com.basha.ecommerce.dto.UserOrderResponse;
import com.basha.ecommerce.enums.OrderStatus;
import com.basha.ecommerce.exception.EmptyCartException;
import com.basha.ecommerce.exception.OrderNotFoundException;
import com.basha.ecommerce.security.CustomUserDetailsService;
import com.basha.ecommerce.security.JwtAuthenticationFilter;
import com.basha.ecommerce.security.JwtService;
import com.basha.ecommerce.service.OrderService;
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

@WebMvcTest(OrderController.class)
@AutoConfigureMockMvc(addFilters = false)
class OrderControllerTest {

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private OrderService orderService;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void placeOrderShouldReturnCreatedOrderSuccessfully() throws Exception {
        OrderItemResponse orderItem = OrderItemResponse.builder()
                .productName("Test Product")
                .quantity(2)
                .price(BigDecimal.valueOf(100.00))
                .subtotal(BigDecimal.valueOf(200.00))
                .build();

        UserOrderResponse orderResponse = UserOrderResponse.builder()
                .orderId(1L)
                .itemResponseList(List.of(orderItem))
                .status(OrderStatus.PLACED)
                .totalAmount(BigDecimal.valueOf(200.00))
                .build();

        when(orderService.placeOrder()).thenReturn(orderResponse);

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(1L))
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.totalAmount").value(200.00));

        verify(orderService).placeOrder();
    }

    @Test
    void placeOrderShouldThrowExceptionWhenCartIsEmpty() throws Exception {
        when(orderService.placeOrder()).thenThrow(new EmptyCartException("Cart is empty"));

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verify(orderService).placeOrder();
    }

    @Test
    void getAllUserOrdersShouldReturnListOfOrders() throws Exception {
        OrderItemResponse orderItem1 = OrderItemResponse.builder()
                .productName("Product 1")
                .quantity(2)
                .price(BigDecimal.valueOf(100.00))
                .subtotal(BigDecimal.valueOf(200.00))
                .build();

        OrderItemResponse orderItem2 = OrderItemResponse.builder()
                .productName("Product 2")
                .quantity(1)
                .price(BigDecimal.valueOf(150.00))
                .subtotal(BigDecimal.valueOf(150.00))
                .build();

        UserOrderResponse order1 = UserOrderResponse.builder()
                .orderId(1L)
                .itemResponseList(List.of(orderItem1))
                .status(OrderStatus.PLACED)
                .totalAmount(BigDecimal.valueOf(200.00))
                .build();

        UserOrderResponse order2 = UserOrderResponse.builder()
                .orderId(2L)
                .itemResponseList(List.of(orderItem2))
                .status(OrderStatus.DELIVERED)
                .totalAmount(BigDecimal.valueOf(150.00))
                .build();

        when(orderService.getUserOrders()).thenReturn(List.of(order1, order2));

        mockMvc.perform(get("/api/orders")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value(1L))
                .andExpect(jsonPath("$[1].orderId").value(2L))
                .andExpect(jsonPath("$.length()").value(2));

        verify(orderService).getUserOrders();
    }

    @Test
    void getAllUserOrdersShouldReturnEmptyListWhenNoOrdersExist() throws Exception {
        when(orderService.getUserOrders()).thenReturn(List.of());

        mockMvc.perform(get("/api/orders")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(orderService).getUserOrders();
    }

    @Test
    void getOrderByIdShouldReturnOrderSuccessfully() throws Exception {
        OrderItemResponse orderItem = OrderItemResponse.builder()
                .productName("Test Product")
                .quantity(2)
                .price(BigDecimal.valueOf(100.00))
                .subtotal(BigDecimal.valueOf(200.00))
                .build();

        UserOrderResponse orderResponse = UserOrderResponse.builder()
                .orderId(1L)
                .itemResponseList(List.of(orderItem))
                .status(OrderStatus.PLACED)
                .totalAmount(BigDecimal.valueOf(200.00))
                .build();

        when(orderService.getOrderById(1L)).thenReturn(orderResponse);

        mockMvc.perform(get("/api/orders/{id}", 1L)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(1L))
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.totalAmount").value(200.00));

        verify(orderService).getOrderById(1L);
    }

    @Test
    void getOrderByIdShouldThrowExceptionWhenOrderNotFound() throws Exception {
        when(orderService.getOrderById(999L)).thenThrow(new OrderNotFoundException("Order not found"));

        mockMvc.perform(get("/api/orders/{id}", 999L)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        verify(orderService).getOrderById(999L);
    }

    @Test
    void getAllAdminOrdersShouldReturnListOfAllOrders() throws Exception {
        OrderItemResponse orderItem1 = OrderItemResponse.builder()
                .productName("Product 1")
                .quantity(2)
                .price(BigDecimal.valueOf(100.00))
                .subtotal(BigDecimal.valueOf(200.00))
                .build();

        OrderItemResponse orderItem2 = OrderItemResponse.builder()
                .productName("Product 2")
                .quantity(1)
                .price(BigDecimal.valueOf(150.00))
                .subtotal(BigDecimal.valueOf(150.00))
                .build();

        AdminOrderResponse order1 = AdminOrderResponse.builder()
                .orderId(1L)
                .userId(1L)
                .userEmail("user1@example.com")
                .itemResponseList(List.of(orderItem1))
                .status(OrderStatus.PLACED)
                .totalAmount(BigDecimal.valueOf(200.00))
                .build();

        AdminOrderResponse order2 = AdminOrderResponse.builder()
                .orderId(2L)
                .userId(2L)
                .userEmail("user2@example.com")
                .itemResponseList(List.of(orderItem2))
                .status(OrderStatus.SHIPPED)
                .totalAmount(BigDecimal.valueOf(150.00))
                .build();

        when(orderService.getAllOrders()).thenReturn(List.of(order1, order2));

        mockMvc.perform(get("/api/admin/orders")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].orderId").value(1L))
                .andExpect(jsonPath("$[0].userEmail").value("user1@example.com"))
                .andExpect(jsonPath("$[1].orderId").value(2L))
                .andExpect(jsonPath("$[1].userEmail").value("user2@example.com"))
                .andExpect(jsonPath("$.length()").value(2));

        verify(orderService).getAllOrders();
    }

    @Test
    void getAllAdminOrdersShouldReturnEmptyListWhenNoOrdersExist() throws Exception {
        when(orderService.getAllOrders()).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/orders")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(orderService).getAllOrders();
    }

    @Test
    void updateOrderStatusShouldUpdateOrderSuccessfully() throws Exception {
        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.SHIPPED);

        OrderItemResponse orderItem = OrderItemResponse.builder()
                .productName("Test Product")
                .quantity(2)
                .price(BigDecimal.valueOf(100.00))
                .subtotal(BigDecimal.valueOf(200.00))
                .build();

        AdminOrderResponse adminOrderResponse = AdminOrderResponse.builder()
                .orderId(1L)
                .userId(1L)
                .userEmail("user@example.com")
                .itemResponseList(List.of(orderItem))
                .status(OrderStatus.SHIPPED)
                .totalAmount(BigDecimal.valueOf(200.00))
                .build();

        when(orderService.updateOrderStatus(eq(1L), any(OrderStatusChangeRequest.class))).thenReturn(adminOrderResponse);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(patch("/api/admin/orders/{id}/status", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(1L))
                .andExpect(jsonPath("$.status").value("SHIPPED"));

        verify(orderService).updateOrderStatus(eq(1L), any(OrderStatusChangeRequest.class));
    }

    @Test
    void updateOrderStatusShouldReturn400WhenStatusIsNull() throws Exception {
        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(null);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(patch("/api/admin/orders/{id}/status", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(orderService);
    }

    @Test
    void updateOrderStatusShouldThrowExceptionWhenOrderNotFound() throws Exception {
        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.SHIPPED);

        when(orderService.updateOrderStatus(eq(999L), any(OrderStatusChangeRequest.class)))
                .thenThrow(new OrderNotFoundException("Order not found"));

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(patch("/api/admin/orders/{id}/status", 999L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isNotFound());

        verify(orderService).updateOrderStatus(eq(999L), any(OrderStatusChangeRequest.class));
    }

    @Test
    void updateOrderStatusShouldHandleAllStatusTransitions() throws Exception {
        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.CANCELLED);

        OrderItemResponse orderItem = OrderItemResponse.builder()
                .productName("Test Product")
                .quantity(2)
                .price(BigDecimal.valueOf(100.00))
                .subtotal(BigDecimal.valueOf(200.00))
                .build();

        AdminOrderResponse adminOrderResponse = AdminOrderResponse.builder()
                .orderId(1L)
                .userId(1L)
                .userEmail("user@example.com")
                .itemResponseList(List.of(orderItem))
                .status(OrderStatus.CANCELLED)
                .totalAmount(BigDecimal.valueOf(200.00))
                .build();

        when(orderService.updateOrderStatus(eq(1L), any(OrderStatusChangeRequest.class))).thenReturn(adminOrderResponse);

        String json = objectMapper.writeValueAsString(request);

        mockMvc.perform(patch("/api/admin/orders/{id}/status", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        verify(orderService).updateOrderStatus(eq(1L), any(OrderStatusChangeRequest.class));
    }

    @Test
    void placeOrderShouldReturnOrderWithMultipleItems() throws Exception {
        OrderItemResponse orderItem1 = OrderItemResponse.builder()
                .productName("Product 1")
                .quantity(2)
                .price(BigDecimal.valueOf(100.00))
                .subtotal(BigDecimal.valueOf(200.00))
                .build();

        OrderItemResponse orderItem2 = OrderItemResponse.builder()
                .productName("Product 2")
                .quantity(1)
                .price(BigDecimal.valueOf(150.00))
                .subtotal(BigDecimal.valueOf(150.00))
                .build();

        UserOrderResponse orderResponse = UserOrderResponse.builder()
                .orderId(1L)
                .itemResponseList(List.of(orderItem1, orderItem2))
                .status(OrderStatus.PLACED)
                .totalAmount(BigDecimal.valueOf(350.00))
                .build();

        when(orderService.placeOrder()).thenReturn(orderResponse);

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itemResponseList.length()").value(2))
                .andExpect(jsonPath("$.totalAmount").value(350.00));

        verify(orderService).placeOrder();
    }
}
