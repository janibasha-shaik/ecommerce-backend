package com.basha.ecommerce.service;

import com.basha.ecommerce.dto.AdminOrderResponse;
import com.basha.ecommerce.dto.OrderItemResponse;
import com.basha.ecommerce.dto.OrderStatusChangeRequest;
import com.basha.ecommerce.dto.UserOrderResponse;
import com.basha.ecommerce.entity.*;
import com.basha.ecommerce.enums.Category;
import com.basha.ecommerce.enums.OrderStatus;
import com.basha.ecommerce.enums.Role;
import com.basha.ecommerce.exception.CartNotFoundException;
import com.basha.ecommerce.exception.EmptyCartException;
import com.basha.ecommerce.exception.InsufficientQuantityException;
import com.basha.ecommerce.exception.OrderNotFoundException;
import com.basha.ecommerce.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private CartRepository cartRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CartItemRepository cartItemRepository;
    @Mock
    private ProductRepository productRepository;
    @InjectMocks
    private OrderService orderService;
    @Captor
    private ArgumentCaptor<Order> orderArgumentCaptor;
    @Mock
    private Authentication authentication;
    @Mock
    private SecurityContext securityContext;


    private void mockAuthenticatedUser(String email) {
    when(securityContext.getAuthentication()).thenReturn(authentication);
    when(authentication.getName()).thenReturn(email);
    SecurityContextHolder.setContext(securityContext);

    }

    private Product createProduct(Long id,String productName,BigDecimal price,Integer quantity,Category category) {
        Product product = new Product();
        product.setId(id);
        product.setName(productName);
        product.setPrice(price);
        product.setStockQuantity(quantity);
        product.setCategory(category);
        return product;
    }
    private CartItem createCartItem(Long id,Cart cart,int quantity,Product product) {
        CartItem cartItem = new CartItem();
        cartItem.setId(id);
        cartItem.setCart(cart);
        cartItem.setQuantity(quantity);
        cartItem.setProduct(product);
        return cartItem;
    }
    private OrderItem createOrderItem(Long id,Order order,String productName,int quantity,BigDecimal price,BigDecimal subTotal) {
        OrderItem orderItem  = new OrderItem();
        orderItem.setId(id);
        orderItem.setOrder(order);
        orderItem.setProductName(productName);
        orderItem.setQuantity(quantity);
        orderItem.setPrice(price);
        orderItem.setSubTotal(subTotal);
        return orderItem;
    }
    private User createUser(Long id,String userName,String password,Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail(userName);
        user.setPassword(password);
        user.setRole(role);
        return user;
    }
    @Test
    void placeOrderShouldPlaceOrderSuccessfully() {
         String userName ="user@gmail.com";

         User user = createUser(2L,userName,"pass",Role.USER);
         Cart cart = new Cart();
         cart.setUser(user);
         cart.setId(1L);

         Product product1 = createProduct(1L, "Apple Iphone 12", BigDecimal.valueOf(45000), 11, Category.ELECTRONICS);
         Product product2 = createProduct(2L, "Apple Iphone 16", BigDecimal.valueOf(95000), 10, Category.ELECTRONICS);


         CartItem cartItem1 = createCartItem(1L,cart,1,product1);
         CartItem cartItem2 = createCartItem(2L,cart,2,product2);

         List<CartItem> cartItemList = new ArrayList<>();

        cartItemList.add(cartItem1);
        cartItemList.add(cartItem2);

        Order order = new Order();
        order.setUser(user);
        order.setId(1L);
        order.setTotal(BigDecimal.valueOf(235000));
        order.setStatus(OrderStatus.PLACED);

        List<OrderItem> orderItemList = new ArrayList<>();

        OrderItem orderItem1 =createOrderItem(1L,order,product1.getName(),cartItem1.getQuantity(),product1.getPrice(),product1.getPrice().multiply(BigDecimal.valueOf(cartItem1.getQuantity())));
        OrderItem orderItem2 =createOrderItem(2L,order,product2.getName(),cartItem2.getQuantity(),product2.getPrice(),product2.getPrice().multiply(BigDecimal.valueOf(cartItem2.getQuantity())));

        orderItemList.add(orderItem1);
        orderItemList.add(orderItem2);

        order.setItems(orderItemList);

         mockAuthenticatedUser(userName);
         when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
         when(cartRepository.findByUser(user)).thenReturn(Optional.of(cart));
         when(cartItemRepository.findByCartAndWithProduct(cart)).thenReturn(cartItemList);

         when(orderRepository.save(any(Order.class))).thenReturn(order);
         doNothing().when(cartItemRepository).deleteAllByCart(cart);

         UserOrderResponse response = orderService.placeOrder();

         verify(userRepository).findByEmail(userName);
         verify(cartRepository).findByUser(user);
         verify(cartItemRepository).findByCartAndWithProduct(cart);
         verify(cartItemRepository).deleteAllByCart(cart);
         verify(orderRepository).save(orderArgumentCaptor.capture());
         Order capturedOrder = orderArgumentCaptor.getValue();
        OrderItemResponse Iphone12 = response.getItemResponseList().stream()
                .filter(item -> "Apple Iphone 12".equals(item.getProductName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Item 'Apple Iphone 12' not found in response"));
         assertAll(
                 ()->assertNotNull(response),
                 ()-> assertEquals(BigDecimal.valueOf(235000), response.getTotalAmount()),
                 ()->assertEquals(2, response.getItemResponseList().size()),
                 ()->assertEquals("Apple Iphone 12", Iphone12.getProductName()),
                 ()->assertEquals(1, Iphone12.getQuantity()),
                 ()->assertEquals(BigDecimal.valueOf(45000), Iphone12.getSubtotal())
        );
OrderItemResponse iPhone12 = capturedOrder.getItems().stream()
        .map(item -> new OrderItemResponse(item.getProductName(), item.getQuantity(),item.getPrice(), item.getSubTotal()))
        .filter(item -> "Apple Iphone 12".equals(item.getProductName()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Item 'Apple Iphone 12' not found in captured order"));

OrderItemResponse iPhone16 = capturedOrder.getItems().stream()
        .map(item -> new OrderItemResponse(item.getProductName(), item.getQuantity(),item.getPrice(), item.getSubTotal()))
        .filter(item -> "Apple Iphone 16".equals(item.getProductName()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Item 'Apple Iphone 16' not found in captured order"));

assertAll(
        ()->assertEquals(BigDecimal.valueOf(235000), capturedOrder.getTotal()),
        ()->assertEquals(user, capturedOrder.getUser()),
        ()->assertEquals("Apple Iphone 12", iPhone12.getProductName()),
        ()->assertEquals("Apple Iphone 16", iPhone16.getProductName()),
        ()->assertEquals(OrderStatus.PLACED, capturedOrder.getStatus()),
        ()->assertEquals(BigDecimal.valueOf(45000), iPhone12.getPrice()),
        ()->assertEquals(BigDecimal.valueOf(95000), iPhone16.getPrice()),
        ()->assertEquals(1, iPhone12.getQuantity()),
        ()->assertEquals(2, iPhone16.getQuantity()),
        ()->assertEquals(BigDecimal.valueOf(45000), iPhone12.getSubtotal()),
        ()->assertEquals(BigDecimal.valueOf(190000), iPhone16.getSubtotal())
);
        assertAll(
                () -> assertEquals(10, product1.getStockQuantity()),
                () -> assertEquals(8, product2.getStockQuantity())

        );

    }
    @Test
    void shouldThrowExceptionWhenUserNotFound(){


        mockAuthenticatedUser("testuser");
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        UsernameNotFoundException ex = assertThrows(UsernameNotFoundException.class, () -> orderService.placeOrder());

        assertEquals("Username not found", ex.getMessage());

        verify(userRepository).findByEmail(anyString());


        verify(cartRepository,never()).findByUser(any(User.class));
        verify(cartItemRepository,never()).findByCartAndWithProduct(any(Cart.class));
        verify(cartItemRepository,never()).deleteAllByCart(any(Cart.class));
        verify(orderRepository,never()).save(any(Order.class));


    }
    @Test
    void placeOrderShouldThrowCartNotFoundException(){
        mockAuthenticatedUser("testuser@gmail.com");
        User user = createUser(1L,"testuser@gmail.com","pass",Role.USER);
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(user));
        when(cartRepository.findByUser(user)).thenReturn(Optional.empty());

        CartNotFoundException ex =  assertThrows(CartNotFoundException.class, () -> orderService.placeOrder());

        assertEquals("Cart not found", ex.getMessage());

        verify(userRepository).findByEmail("testuser@gmail.com");
        verify(cartRepository).findByUser(user);

        verify(cartItemRepository,never()).findByCartAndWithProduct(any(Cart.class));
        verify(cartItemRepository,never()).deleteAllByCart(any(Cart.class));
        verify(orderRepository,never()).save(any(Order.class));

    }
    @Test
    void placeOrderShouldThrowEmptyCartException(){
        mockAuthenticatedUser("testuser@gmail.com");
        User user = createUser(1L,"testuser@gmail.com","pass",Role.USER);
        Cart cart = new Cart();
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(user));
        when(cartRepository.findByUser(user)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartAndWithProduct(any(Cart.class))).thenReturn(Collections.emptyList());

        EmptyCartException ex =  assertThrows(EmptyCartException.class, () -> orderService.placeOrder());

        assertEquals("Empty Cart", ex.getMessage());

        verify(userRepository).findByEmail("testuser@gmail.com");
        verify(cartRepository).findByUser(user);
        verify(cartItemRepository).findByCartAndWithProduct(any(Cart.class));

        verify(cartItemRepository,never()).deleteAllByCart(any(Cart.class));
        verify(orderRepository,never()).save(any(Order.class));

    }
    @Test
    void placeOrderShouldThrowInsufficientQuantityException(){
        mockAuthenticatedUser("testuser@gmail.com");
        User user = createUser(1L,"testuser@gmail.com","pass",Role.USER);
        Cart cart = new Cart();
        cart.setUser(user);
        cart.setId(10L);

        Product product = createProduct(1L, "Apple Iphone 12", BigDecimal.valueOf(45000), 10, Category.ELECTRONICS);



        List<CartItem> cartItems = new ArrayList<>();
        CartItem cartItem = new CartItem();
        cartItem.setProduct(product);
        cartItem.setQuantity(11);
        cartItems.add(cartItem);

        cart.setCartItems(cartItems);

        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(user));
        when(cartRepository.findByUser(user)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartAndWithProduct(cart)).thenReturn(cartItems);

        InsufficientQuantityException ex =  assertThrows(InsufficientQuantityException.class, () -> orderService.placeOrder());

        assertEquals("Insufficient Quantity", ex.getMessage());

        verify(userRepository).findByEmail("testuser@gmail.com");
        verify(cartRepository).findByUser(user);
        verify(cartItemRepository).findByCartAndWithProduct(any(Cart.class));
        assertEquals(10, product.getStockQuantity());
        verify(cartItemRepository,never()).deleteAllByCart(any(Cart.class));
        verify(orderRepository,never()).save(any(Order.class));
    }
    @Test
    void getUserOrdersShouldReturnUserOrders() {
        mockAuthenticatedUser("testuser@gmail.com");
        User user = createUser(1L,"testuser@gmail.com","pass",Role.USER);
        Order order1 = new Order();
        order1.setUser(user);
        OrderItem orderItem1 = createOrderItem(1L,order1,"Apple Iphone 12",1,BigDecimal.valueOf(45000),BigDecimal.valueOf(45000));
        OrderItem orderItem2 = createOrderItem(2L,order1,"Apple Iphone 16",2,BigDecimal.valueOf(95000),BigDecimal.valueOf(190000));
        List<OrderItem> orderItems = new ArrayList<>();
        orderItems.add(orderItem1);
        orderItems.add(orderItem2);
        order1.setItems(orderItems);
        order1.setStatus(OrderStatus.PLACED);
        order1.setTotal(BigDecimal.valueOf(235000));
        order1.setId(1L);
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(user));
        when(orderRepository.findAllByUser(user)).thenReturn(List.of(order1));

        List<UserOrderResponse> result = orderService.getUserOrders();

        assertEquals(1, result.size());
        UserOrderResponse responseOrder = result.get(0);




        assertAll(
                ()->assertEquals(1L,responseOrder.getOrderId()),
                ()->assertEquals(OrderStatus.PLACED,responseOrder.getStatus()),
                ()->assertEquals(BigDecimal.valueOf(235000),responseOrder.getTotalAmount()),
                ()->assertEquals(2,responseOrder.getItemResponseList().size())
        );
        OrderItemResponse responseOrderItem1 = responseOrder.getItemResponseList().stream()
                .filter(item -> "Apple Iphone 12".equals(item.getProductName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Item 'Apple Iphone 12' not found in response"));


        assertAll(

                ()-> assertEquals("Apple Iphone 12",responseOrderItem1.getProductName()),
                ()-> assertEquals(1,responseOrderItem1.getQuantity()),
                ()-> assertEquals(BigDecimal.valueOf(45000),responseOrderItem1.getPrice()),
                ()-> assertEquals(BigDecimal.valueOf(45000),responseOrderItem1.getSubtotal())


        );
        verify(userRepository).findByEmail("testuser@gmail.com");
        verify(orderRepository).findAllByUser(user);


    }

    @Test
    void getUserOrdersShouldThrowUsernameNotFoundExceptionWhenUserNotFound() {
        mockAuthenticatedUser("testuser@gmail.com");
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.empty());

        UsernameNotFoundException ex = assertThrows(UsernameNotFoundException.class, () -> orderService.getUserOrders());
        assertEquals("Username not found", ex.getMessage());

        verify(userRepository).findByEmail("testuser@gmail.com");
        verifyNoInteractions(orderRepository);
    }

    @Test
    void getOrderByIdShouldReturnOrderSuccessfully() {
        //Arrange

        mockAuthenticatedUser("testuser@gmail.com");
        User user = createUser(1L,"testuser@gmail.com","pass",Role.USER);
        Order order = new Order();
        order.setUser(user);
        order.setId(1L);

        OrderItem item = createOrderItem(1L, order, "Apple Iphone 12", 1, BigDecimal.valueOf(45000), BigDecimal.valueOf(45000));
        List<OrderItem> orderItems = new ArrayList<>();
        orderItems.add(item);
        order.setItems(orderItems);
        order.setStatus(OrderStatus.PLACED);
        order.setTotal(BigDecimal.valueOf(235000));

        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(user));
        when(orderRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(order));


        //Act

        UserOrderResponse result = orderService.getOrderById(1L);


        //Assert

        assertNotNull(result);
        assertEquals(1,orderItems.size());

        OrderItemResponse Iphone12 = result.getItemResponseList().stream()
                .filter(itemResponse -> "Apple Iphone 12".equals(itemResponse.getProductName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Item 'Apple Iphone 12' not found in response"));

        assertAll(
                ()->assertEquals("Apple Iphone 12",Iphone12.getProductName()),
                ()->assertEquals(1,Iphone12.getQuantity()),
                ()->assertEquals(BigDecimal.valueOf(45000),Iphone12.getPrice()),
                ()->assertEquals(BigDecimal.valueOf(45000),Iphone12.getSubtotal())
        );

        assertAll(
                ()->assertEquals(1L,result.getOrderId()),
                ()->assertEquals(OrderStatus.PLACED,result.getStatus()),
                ()->assertEquals(BigDecimal.valueOf(235000),result.getTotalAmount())
        );
    }

    @Test
    void getOrderByIdShouldThrowUsernameNotFoundExceptionWhenOrderNotFound() {
        //Arrange
        mockAuthenticatedUser("testuser@gmail.com");
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.empty());

        //Act
        UsernameNotFoundException ex = assertThrows(UsernameNotFoundException.class,()->orderService.getOrderById(1L));

        //Assert
        assertEquals("Username not found", ex.getMessage());
        verify(userRepository).findByEmail("testuser@gmail.com");
        verifyNoInteractions(orderRepository);
    }
    @Test
    void getOrderByIdShouldThrowOrderNotFoundExceptionWhenOrderNotFound() {
        //Arrange
        mockAuthenticatedUser("testuser@gmail.com");
        User user = createUser(1L,"testuser@gmail.com","pass",Role.USER);
        when(userRepository.findByEmail("testuser@gmail.com")).thenReturn(Optional.of(user));
        when(orderRepository.findByIdAndUser(1L, user)).thenReturn(Optional.empty());

        //Act
        OrderNotFoundException ex = assertThrows(OrderNotFoundException.class,()->orderService.getOrderById(1L));

        //Assert
        assertEquals("Order not found", ex.getMessage());
        verify(userRepository).findByEmail("testuser@gmail.com");
        verify(orderRepository).findByIdAndUser(1L, user);
    }
    @Test
    void updateOrderStatusShouldUpdateOrderStatusSuccessfully() {
        //Arrange
        User user = createUser(1L,"testuser@gmail.com","pass",Role.USER);
        Order existingOrder = new Order();
        existingOrder.setUser(user);
        existingOrder.setId(1L);
        OrderItem existingOrderItem = createOrderItem(1L, existingOrder, "Apple Iphone 12", 1, BigDecimal.valueOf(45000), BigDecimal.valueOf(45000));
        existingOrder.setStatus(OrderStatus.PLACED);
        existingOrder.setTotal(BigDecimal.valueOf(235000));
        List<OrderItem> existingOrderItems = new ArrayList<>();
        existingOrderItems.add(existingOrderItem);
        existingOrder.setItems(existingOrderItems);

        Order updatedOrder = new Order();
        updatedOrder.setUser(user);
        updatedOrder.setId(1L);
        OrderItem updatedOrderItem = createOrderItem(1L, updatedOrder, "Apple Iphone 12", 1, BigDecimal.valueOf(45000), BigDecimal.valueOf(45000));
        List<OrderItem> updatedOrderItems = new ArrayList<>();
        updatedOrderItems.add(updatedOrderItem);
        updatedOrder.setItems(updatedOrderItems);
        updatedOrder.setStatus(OrderStatus.SHIPPED);
        updatedOrder.setTotal(BigDecimal.valueOf(235000));

        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.SHIPPED);

        when(orderRepository.findByIdWithUser(1L)).thenReturn(Optional.of(existingOrder));
        when(orderRepository.save(any(Order.class))).thenReturn(updatedOrder);

        //Act
        AdminOrderResponse response  = orderService.updateOrderStatus(1L, request);

        //Assert
        assertNotNull(response);
        verify(orderRepository).save(orderArgumentCaptor.capture());
        Order savedOrder = orderArgumentCaptor.getValue();
        assertNotNull(savedOrder);
        OrderItem savedOrderItem = savedOrder.getItems().stream()
                .filter(item -> "Apple Iphone 12".equals(item.getProductName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Item 'Apple Iphone 12' not found in saved order"));
        assertAll(

                ()->assertEquals(OrderStatus.SHIPPED, savedOrder.getStatus()),
                ()->assertEquals(BigDecimal.valueOf(235000), savedOrder.getTotal()),
                ()->assertEquals(user, savedOrder.getUser()),
                ()->assertEquals("Apple Iphone 12", savedOrderItem.getProductName()),
                ()->assertEquals(1, savedOrderItem.getQuantity()),
                ()->assertEquals(BigDecimal.valueOf(45000), savedOrderItem.getPrice()),
                ()->assertEquals(BigDecimal.valueOf(45000), savedOrderItem.getSubTotal())
        );

        OrderItemResponse savedOrderItemResponse = response.getItemResponseList().stream()
                .filter(item -> "Apple Iphone 12".equals(item.getProductName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Item 'Apple Iphone 12' not found in response"));

        assertAll(
                ()-> assertEquals(OrderStatus.SHIPPED, response.getStatus()),
                ()->assertEquals(BigDecimal.valueOf(235000), response.getTotalAmount()),
                ()->assertEquals("Apple Iphone 12", savedOrderItemResponse.getProductName()),
                ()->assertEquals(1, savedOrderItemResponse.getQuantity()),
                ()->assertEquals(BigDecimal.valueOf(45000), savedOrderItemResponse.getPrice()),
                ()->assertEquals(BigDecimal.valueOf(45000), savedOrderItemResponse.getSubtotal())
        );
    }
    @Test
    void updateOrderStatusShouldThrowOrderNotFoundExceptionWhenOrderNotFound() {
        //Arrange
        when(orderRepository.findByIdWithUser(1L)).thenReturn(Optional.empty());
        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.SHIPPED);
        //Act
       OrderNotFoundException ex  =assertThrows(OrderNotFoundException.class, () -> orderService.updateOrderStatus(1L, request));

       //Arrange
       assertEquals("Order not found", ex.getMessage());
       verify(orderRepository).findByIdWithUser(1L);
       verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void updateOrderStatusShouldDeliverShippedOrder() {

        //Arrange
        User user = createUser(1L,"testuser@gmail.com","pass",Role.USER);
        Order existingOrder = new Order();
        existingOrder.setUser(user);
        existingOrder.setId(1L);
        OrderItem existingOrderItem = createOrderItem(1L, existingOrder, "Apple Iphone 12", 1, BigDecimal.valueOf(45000), BigDecimal.valueOf(45000));
        existingOrder.setStatus(OrderStatus.SHIPPED);
        existingOrder.setTotal(BigDecimal.valueOf(235000));
        List<OrderItem> existingOrderItems = new ArrayList<>();
        existingOrderItems.add(existingOrderItem);
        existingOrder.setItems(existingOrderItems);

        Order updatedOrder = new Order();
        updatedOrder.setUser(user);
        updatedOrder.setId(1L);
        OrderItem updatedOrderItem = createOrderItem(1L, updatedOrder, "Apple Iphone 12", 1, BigDecimal.valueOf(45000), BigDecimal.valueOf(45000));
        List<OrderItem> updatedOrderItems = new ArrayList<>();
        updatedOrderItems.add(updatedOrderItem);
        updatedOrder.setItems(updatedOrderItems);
        updatedOrder.setStatus(OrderStatus.DELIVERED);
        updatedOrder.setTotal(BigDecimal.valueOf(235000));

        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.DELIVERED);

        when(orderRepository.findByIdWithUser(1L)).thenReturn(Optional.of(existingOrder));
        when(orderRepository.save(any(Order.class))).thenReturn(updatedOrder);

        //Act
        AdminOrderResponse response  = orderService.updateOrderStatus(1L, request);

        // Assert
        verify(orderRepository).findByIdWithUser(1L);
        verify(orderRepository).save(orderArgumentCaptor.capture());

        Order captured = orderArgumentCaptor.getValue();

        assertAll(
                () -> assertEquals(1L, captured.getId()),
                () -> assertEquals(OrderStatus.DELIVERED, captured.getStatus()),
                () -> assertEquals(OrderStatus.DELIVERED, response.getStatus())
        );
    }
    @Test
    void updateOrderStatusShouldCancelPlacedOrder() {

        User user = createUser(1L, "testuser@gmail.com", "pass", Role.USER);

        Order existingOrder = createOrder(user, 1L, OrderStatus.PLACED);

        Order updatedOrder = createOrder(user, 1L, OrderStatus.CANCELLED);

        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.CANCELLED);

        when(orderRepository.findByIdWithUser(1L))
                .thenReturn(Optional.of(existingOrder));

        when(orderRepository.save(any(Order.class)))
                .thenReturn(updatedOrder);

        AdminOrderResponse response =
                orderService.updateOrderStatus(1L, request);

        verify(orderRepository).findByIdWithUser(1L);
        verify(orderRepository).save(orderArgumentCaptor.capture());

        Order captured = orderArgumentCaptor.getValue();

        assertAll(
                () -> assertEquals(1L, captured.getId()),
                () -> assertEquals(OrderStatus.CANCELLED, captured.getStatus()),
                () -> assertEquals(OrderStatus.CANCELLED, response.getStatus())
        );
    }
    @Test
    void updateOrderStatusShouldThrowExceptionWhenPlacedOrderMovedToDelivered() {

        User user = createUser(1L, "testuser@gmail.com", "pass", Role.USER);

        Order order = createOrder(user, 1L, OrderStatus.PLACED);

        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.DELIVERED);

        when(orderRepository.findByIdWithUser(1L))
                .thenReturn(Optional.of(order));

        IllegalStateException ex =
                assertThrows(
                        IllegalStateException.class,
                        () -> orderService.updateOrderStatus(1L, request));

        assertEquals("Invalid status transition", ex.getMessage());

        verify(orderRepository).findByIdWithUser(1L);
        verify(orderRepository, never()).save(any());
    }
    @Test
    void updateOrderStatusShouldThrowExceptionWhenShippedOrderMovedToCancelled() {

        User user = createUser(1L, "testuser@gmail.com", "pass", Role.USER);

        Order order = createOrder(user, 1L, OrderStatus.SHIPPED);

        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.CANCELLED);

        when(orderRepository.findByIdWithUser(1L))
                .thenReturn(Optional.of(order));

        IllegalStateException ex =
                assertThrows(
                        IllegalStateException.class,
                        () -> orderService.updateOrderStatus(1L, request));

        assertEquals("Invalid status transition", ex.getMessage());

        verify(orderRepository).findByIdWithUser(1L);
        verify(orderRepository, never()).save(any());
    }
    @Test
    void updateOrderStatusShouldThrowExceptionWhenDeliveredOrderMovedToShipped() {

        User user = createUser(1L, "testuser@gmail.com", "pass", Role.USER);

        Order order = createOrder(user, 1L, OrderStatus.DELIVERED);

        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.SHIPPED);

        when(orderRepository.findByIdWithUser(1L))
                .thenReturn(Optional.of(order));

        IllegalStateException ex =
                assertThrows(
                        IllegalStateException.class,
                        () -> orderService.updateOrderStatus(1L, request));

        assertEquals("Invalid status transition", ex.getMessage());

        verify(orderRepository).findByIdWithUser(1L);
        verify(orderRepository, never()).save(any());
    }
    @Test
    void updateOrderStatusShouldThrowExceptionWhenCancelledOrderMovedToShipped() {

        User user = createUser(1L, "testuser@gmail.com", "pass", Role.USER);

        Order order = createOrder(user, 1L, OrderStatus.CANCELLED);

        OrderStatusChangeRequest request = new OrderStatusChangeRequest();
        request.setStatus(OrderStatus.SHIPPED);

        when(orderRepository.findByIdWithUser(1L))
                .thenReturn(Optional.of(order));

        IllegalStateException ex =
                assertThrows(
                        IllegalStateException.class,
                        () -> orderService.updateOrderStatus(1L, request));

        assertEquals("Invalid status transition", ex.getMessage());

        verify(orderRepository).findByIdWithUser(1L);
        verify(orderRepository, never()).save(any());
    }
    @Test
    void getAllOrdersShouldReturnAllOrdersSuccessfully() {
        //Arrange

        //Order1
        Order order1 =  new Order();
        order1.setId(1L);
        User user1 = createUser(1L,"testuser1@gmail.com","pass1",Role.USER);
        order1.setUser(user1);
        OrderItem orderItem1 =  createOrderItem(1L,order1,"Apple Iphone 12",1,BigDecimal.valueOf(45000),BigDecimal.valueOf(45000));
        List<OrderItem> orderItems = Arrays.asList(orderItem1);
        order1.setItems(orderItems);
        order1.setStatus(OrderStatus.PLACED);
        order1.setTotal(BigDecimal.valueOf(235000));

        // Order2
        Order order2 = new Order();
        order2.setId(2L);
        User user2 = createUser(1L,"testuser2@gmail.com","pass2",Role.USER);
        order2.setUser(user2);
        OrderItem orderItem2 = createOrderItem(2L,order2,"Apple Iphone 16",2,BigDecimal.valueOf(95000),BigDecimal.valueOf(190000));
        List<OrderItem> orderItems2 = Arrays.asList(orderItem2);
        order2.setItems(orderItems2);
        order2.setStatus(OrderStatus.SHIPPED);
        order2.setTotal(BigDecimal.valueOf(235000));

        List<Order> allOrders = Arrays.asList(order1,order2);
        when(orderRepository.findAllWithUser()).thenReturn(allOrders);

        //Act
        List<AdminOrderResponse> response = orderService.getAllOrders();

        //Assert
        verify(orderRepository, times(1)).findAllWithUser();
        assertNotNull(response);
        assertEquals(2, response.size());
        AdminOrderResponse responseOrder1 = response.get(0);
        OrderItemResponse responseItem = responseOrder1.getItemResponseList().stream()
                .filter(item -> "Apple Iphone 12".equals(item.getProductName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Item 'Apple Iphone 12' not found in response"));

        assertAll(
                ()->assertEquals(1L,responseOrder1.getOrderId()),
                ()->assertEquals(OrderStatus.PLACED,responseOrder1.getStatus()),
                ()->assertEquals(BigDecimal.valueOf(235000),responseOrder1.getTotalAmount())

        );

        assertAll(
                ()->assertEquals("Apple Iphone 12",responseItem.getProductName()),
                ()->assertEquals(1,responseItem.getQuantity()),
                ()->assertEquals(BigDecimal.valueOf(45000),responseItem.getPrice()),
                ()->assertEquals(BigDecimal.valueOf(45000),responseItem.getSubtotal())
        );



    }
    private Order createOrder(User user, Long id, OrderStatus status) {

        Order order = new Order();
        order.setId(id);
        order.setUser(user);
        order.setStatus(status);
        order.setTotal(BigDecimal.valueOf(235000));

        OrderItem item = createOrderItem(
                1L,
                order,
                "Apple Iphone 12",
                1,
                BigDecimal.valueOf(45000),
                BigDecimal.valueOf(45000));

        order.setItems(List.of(item));

        return order;
    }
    @AfterEach
    void tearDown() {
        securityContext.setAuthentication(null);
    }
}