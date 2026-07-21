package com.basha.ecommerce.integration;

import com.basha.ecommerce.dto.OrderStatusChangeRequest;
import com.basha.ecommerce.dto.UserOrderResponse;
import com.basha.ecommerce.entity.*;
import com.basha.ecommerce.enums.Category;
import com.basha.ecommerce.enums.OrderStatus;
import com.basha.ecommerce.enums.Role;
import com.basha.ecommerce.repository.*;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Transactional
class OrderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    private User testUser;
    private Product testProduct;
    private Cart testCart;

    @BeforeEach
    void setUp() {
        orderItemRepository.deleteAll();
        orderRepository.deleteAll();
        cartItemRepository.deleteAll();
        cartRepository.deleteAll();
        productRepository.deleteAll();
        userRepository.deleteAll();

        testUser = new User();
        testUser.setEmail("orderuser@example.com");
        testUser.setPassword("password123");
        testUser.setRole(Role.USER);
        userRepository.save(testUser);

        testProduct = new Product();
        testProduct.setName("Order Test Product");
        testProduct.setPrice(BigDecimal.valueOf(1000));
        testProduct.setCategory(Category.ELECTRONICS);
        testProduct.setStockQuantity(100);
        productRepository.save(testProduct);
    }

    private void setupCartWithItem() {

        testCart = new Cart();
        testCart.setUser(testUser);
        cartRepository.save(testCart);

        CartItem item = new CartItem();
        item.setCart(testCart);
        item.setProduct(testProduct);
        item.setQuantity(2);

        cartItemRepository.save(item);
    }
    @Test
    @WithMockUser(username = "orderuser@example.com")
    void placeOrderShouldCreateOrder() throws Exception {

        setupCartWithItem();

        mockMvc.perform(post("/api/orders"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.totalAmount").value(2000))
                .andExpect(jsonPath("$.itemResponseList.length()").value(1));

        assertEquals(1, orderRepository.count());

        Order order = orderRepository.findAll().get(0);

        assertEquals(OrderStatus.PLACED, order.getStatus());
        assertEquals(BigDecimal.valueOf(2000), order.getTotal());
    }
    @Test
    @WithMockUser(username = "orderuser@example.com")
    void placeOrderShouldReturnBadRequestWhenCartIsEmpty() throws Exception {

        Cart cart = new Cart();
        cart.setUser(testUser);

        cartRepository.save(cart);

        mockMvc.perform(post("/api/orders"))
                .andExpect(status().isBadRequest());
    }
    @Test
    @WithMockUser(username = "orderuser@example.com")
    void placeOrderShouldClearCartAfterOrder() throws Exception {

        setupCartWithItem();

        mockMvc.perform(post("/api/orders"))
                .andExpect(status().isCreated());

        Cart cart = cartRepository.findByUser(testUser).orElseThrow();

        assertNull(cart.getCartItems());
    }
    @Test
    @WithMockUser(username = "orderuser@example.com")
    void getUserOrdersShouldReturnUserOrders() throws Exception {

        setupCartWithItem();

        mockMvc.perform(post("/api/orders"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("PLACED"))
                .andExpect(jsonPath("$[0].totalAmount").value(2000))
                .andExpect(jsonPath("$[0].itemResponseList.length()").value(1));

        assertEquals(1, orderRepository.count());
    }

    @Test
    @WithMockUser(username = "orderuser@example.com")
    void getOrderByIdShouldReturnOrderSuccessfully() throws Exception {

        setupCartWithItem();

        String response = mockMvc.perform(post("/api/orders"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UserOrderResponse createdOrder =
                objectMapper.readValue(response, UserOrderResponse.class);

        mockMvc.perform(get("/api/orders/{id}", createdOrder.getOrderId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(createdOrder.getOrderId()))
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.totalAmount").value(2000));
    }
    @Test
    @WithMockUser(username = "orderuser@example.com")
    void getOrderByIdShouldReturn404WhenOrderNotFound() throws Exception {

        mockMvc.perform(get("/api/orders/{id}",999))
                .andExpect(status().isNotFound());
    }
    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllAdminOrdersShouldReturnAllOrders() throws Exception {

        User user1 = new User();
        user1.setEmail("user1@example.com");
        user1.setPassword("password");
        user1.setRole(Role.USER);
        userRepository.save(user1);

        User user2 = new User();
        user2.setEmail("user2@example.com");
        user2.setPassword("password");
        user2.setRole(Role.USER);
        userRepository.save(user2);

        Order order1 = new Order();
        order1.setUser(user1);
        order1.setStatus(OrderStatus.PLACED);
        order1.setTotal(BigDecimal.valueOf(1000));
        orderRepository.save(order1);

        Order order2 = new Order();
        order2.setUser(user2);
        order2.setStatus(OrderStatus.SHIPPED);
        order2.setTotal(BigDecimal.valueOf(2000));
        orderRepository.save(order2);

        mockMvc.perform(get("/api/admin/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].status").exists())
                .andExpect(jsonPath("$[1].status").exists());
    }
    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllAdminOrdersShouldReturnEmpty() throws Exception {

        mockMvc.perform(get("/api/admin/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
    @Test
    @WithMockUser(roles = "ADMIN")
    void updateOrderStatusShouldUpdateSuccessfully() throws Exception {

        Order order = new Order();
        order.setUser(testUser);
        order.setStatus(OrderStatus.PLACED);
        order.setTotal(BigDecimal.valueOf(1000));

        orderRepository.save(order);

        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.SHIPPED);

        mockMvc.perform(
                        patch("/api/admin/orders/{id}/status", order.getId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHIPPED"))
                .andExpect(jsonPath("$.orderId").value(order.getId()));

        Order updated = orderRepository.findById(order.getId()).orElseThrow();

        assertEquals(OrderStatus.SHIPPED, updated.getStatus());
    }
    @Test
    @WithMockUser(roles = "ADMIN")
    void updateOrderStatusShouldReturn404() throws Exception {

        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.SHIPPED);

        mockMvc.perform(
                        patch("/api/admin/orders/{id}/status", 999)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isNotFound());
    }
    @Test
    @WithMockUser(roles = "ADMIN")
    void updateOrderStatusShouldHandleMultipleTransitions() throws Exception {

        Order order = new Order();
        order.setUser(testUser);
        order.setStatus(OrderStatus.PLACED);
        order.setTotal(BigDecimal.valueOf(1000));

        orderRepository.save(order);

        OrderStatusChangeRequest request = new OrderStatusChangeRequest();

        request.setStatus(OrderStatus.SHIPPED);

        mockMvc.perform(
                        patch("/api/admin/orders/{id}/status", order.getId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHIPPED"));

        request.setStatus(OrderStatus.DELIVERED);

        mockMvc.perform(
                        patch("/api/admin/orders/{id}/status", order.getId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));

        Order updated = orderRepository.findById(order.getId()).orElseThrow();

        assertEquals(OrderStatus.DELIVERED, updated.getStatus());
    }
    @Test
    @WithMockUser(username = "orderuser@example.com")
    void placeOrderShouldCreateOrderItemsWithCorrectData() throws Exception {

        setupCartWithItem();

        mockMvc.perform(post("/api/orders"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itemResponseList.length()").value(1))
                .andExpect(jsonPath("$.itemResponseList[0].productName")
                        .value("Order Test Product"))
                .andExpect(jsonPath("$.itemResponseList[0].quantity")
                        .value(2))
                .andExpect(jsonPath("$.itemResponseList[0].price")
                        .value(1000));
    }
    @Test
    @WithMockUser(roles = "ADMIN")
    void getAllAdminOrdersShouldIncludeUserDetails() throws Exception {

        Order order = new Order();
        order.setUser(testUser);
        order.setStatus(OrderStatus.PLACED);
        order.setTotal(BigDecimal.valueOf(1000));

        orderRepository.save(order);

        mockMvc.perform(get("/api/admin/orders"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId")
                        .value(testUser.getId()))
                .andExpect(jsonPath("$[0].userEmail")
                        .value("orderuser@example.com"));
    }
    @Test
    @WithMockUser(username = "orderuser@example.com")
    void placeOrderShouldSetPlacedStatusByDefault() throws Exception {

        setupCartWithItem();

        mockMvc.perform(post("/api/orders"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status")
                        .value("PLACED"));
    }
    @Test
    @WithMockUser(username = "orderuser@example.com")
    void placeOrderShouldPreserveOrderAmount() throws Exception {

        setupCartWithItem();

        String response = mockMvc.perform(post("/api/orders"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UserOrderResponse dto =
                objectMapper.readValue(response, UserOrderResponse.class);

        Order saved =
                orderRepository.findById(dto.getOrderId()).orElseThrow();

        assertEquals(BigDecimal.valueOf(2000), saved.getTotal());
    }

}
