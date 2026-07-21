package com.basha.ecommerce.service;


import com.basha.ecommerce.dto.AdminOrderResponse;
import com.basha.ecommerce.dto.OrderItemResponse;
import com.basha.ecommerce.dto.UserOrderResponse;
import com.basha.ecommerce.dto.OrderStatusChangeRequest;
import com.basha.ecommerce.entity.*;
import com.basha.ecommerce.enums.OrderStatus;
import com.basha.ecommerce.exception.*;
import com.basha.ecommerce.repository.CartItemRepository;
import com.basha.ecommerce.repository.CartRepository;
import com.basha.ecommerce.repository.OrderRepository;
import com.basha.ecommerce.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@Slf4j
public class OrderService {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderRepository orderRepository;
    public OrderService(UserRepository userRepository, CartRepository cartRepository, CartItemRepository cartItemRepository, OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.orderRepository = orderRepository;
    }
    private User getCurrentAuthUser() {
        String userName = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(userName).orElseThrow(()->new UsernameNotFoundException("Username not found"));
    }
    @Transactional
    @PreAuthorize("hasRole('USER')")
    public UserOrderResponse placeOrder(){
        User user = getCurrentAuthUser();
        Cart cart = cartRepository.findByUser(user).orElseThrow(()->new CartNotFoundException("Cart not found"));
        List<CartItem> cartItems = cartItemRepository.findByCartAndWithProduct(cart);
        if(cartItems.isEmpty()){
            log.warn("Empty cart user={},cartId={}",user.getEmail(),cart.getId());
            throw new EmptyCartException("Empty Cart");
        }
        Order order = new Order();
        List<OrderItem> orderItems  = new ArrayList<>();
        BigDecimal totalPrice=BigDecimal.ZERO;
        for(CartItem cartItem : cartItems){
            if(cartItem.getQuantity()>cartItem.getProduct().getStockQuantity()){
                log.warn("Requested quantity is greater than available quantity user={},cartId={},cartItemId={}",user.getEmail(),cart.getId(),cartItem.getId());
                throw new InsufficientQuantityException("Insufficient Quantity");
            }
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            Product product = cartItem.getProduct();
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setPrice(product.getPrice());
            orderItem.setProductName(product.getName());
            BigDecimal subTotal = BigDecimal.valueOf(cartItem.getQuantity()).multiply(product.getPrice());
            orderItem.setSubTotal(subTotal);
            totalPrice = totalPrice.add(subTotal);
            product.setStockQuantity(product.getStockQuantity()-cartItem.getQuantity());
            orderItems.add(orderItem);
        }
        order.setItems(orderItems);
        order.setUser(user);
        order.setStatus(OrderStatus.PLACED);
        order.setTotal(totalPrice);
        Order savedOrder = orderRepository.save(order);
        log.info("Order placed successfully user={},cartId={},orderId={}",user.getEmail(),cart.getId(),savedOrder.getId());
        cartItemRepository.deleteAllByCart(cart);
        log.info("Cart items deleted successfully user={},cartId={}",user.getEmail(),cart.getId());
        return convertToUserOrderResponse(savedOrder);
    }
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('USER')")
    public List<UserOrderResponse> getUserOrders(){
        User user = getCurrentAuthUser();
        List<Order> orders = orderRepository.findAllByUser(user);
        return convertOrdersToUserOrderResponse(orders);
    }
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('USER')")
    public UserOrderResponse getOrderById(Long id){
        User user = getCurrentAuthUser();
        Order order = orderRepository.findByIdAndUser(id,user).orElseThrow(()-> {
                    log.warn("Order not found for user={},id={}", user.getEmail(), id);
                    return new OrderNotFoundException("Order not found");
                }
            );


        return convertToUserOrderResponse(order);
    }
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public AdminOrderResponse updateOrderStatus(Long id, OrderStatusChangeRequest request){

        Order order = orderRepository.findByIdWithUser(id).orElseThrow(()->{
            log.warn("Order not found with Id={}",id);
            return new OrderNotFoundException("Order not found");
        });


        validateOrderStatus(order.getStatus(),request.getStatus());
        order.setStatus(request.getStatus());
        Order updatedOrder = orderRepository.save(order);
        log.info("Order updated successfully with Id={},updatedStatus={}",updatedOrder.getId(),updatedOrder.getStatus());
        return convertToAdminOrderResponse(updatedOrder);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<AdminOrderResponse> getAllOrders(){
        List<Order> orders = orderRepository.findAllWithUser();
        return convertOrdersToAdminOrderResponse(orders);
    }
    private List<UserOrderResponse> convertOrdersToUserOrderResponse(List<Order> orders){
        List<UserOrderResponse> userOrderResponse = new ArrayList<>();
        for(Order order : orders ){
            userOrderResponse.add(convertToUserOrderResponse(order));
        }
        return userOrderResponse;
    }
    private List<AdminOrderResponse> convertOrdersToAdminOrderResponse(List<Order> orders){
        List<AdminOrderResponse> adminOrderResponse = new ArrayList<>();
        for(Order order : orders ){
            adminOrderResponse.add(convertToAdminOrderResponse(order));
        }
        return adminOrderResponse;
    }
    private UserOrderResponse convertToUserOrderResponse(Order order){
        return UserOrderResponse.builder()
                .orderId(order.getId())
                .status(order.getStatus())
                .itemResponseList(convertToOrderItems(order.getItems()))
                .totalAmount(order.getTotal())
                .build();

    }
    private AdminOrderResponse convertToAdminOrderResponse(Order order){
        return AdminOrderResponse.builder()
                .orderId(order.getId())
                .status(order.getStatus())
                .userId(order.getUser().getId())
                .userEmail(order.getUser().getEmail())
                .itemResponseList(convertToOrderItems(order.getItems()))
                .totalAmount(order.getTotal())
                .build();

    }
    private List<OrderItemResponse> convertToOrderItems(List<OrderItem> orderItems){
        if (orderItems == null) {
            return Collections.emptyList();
        }
        List<OrderItemResponse> orderItemList = new ArrayList<>();
        for(OrderItem orderItem : orderItems){
            OrderItemResponse item = OrderItemResponse.builder()
                    .price(orderItem.getPrice())
                    .productName(orderItem.getProductName())
                    .quantity(orderItem.getQuantity())
                    .subtotal(orderItem.getSubTotal())
                    .build();
            orderItemList.add(item);
        }
        return orderItemList;

    }
    private void validateOrderStatus(OrderStatus currentStatus,OrderStatus newStatus){
        switch(currentStatus){
            case PLACED:
                if(newStatus != OrderStatus.CANCELLED && newStatus != OrderStatus.SHIPPED){
                    log.warn("Invalid order status transition current={},requested={}",currentStatus,newStatus);
                    throw new IllegalStateException("Invalid status transition");
                }
                break;
            case SHIPPED:
                if(newStatus!=OrderStatus.DELIVERED){
                    log.warn("Invalid order status transition current={},requested={}",currentStatus,newStatus);
                    throw new IllegalStateException("Invalid status transition");
                }
                break;
            case DELIVERED:
            case CANCELLED:
                log.warn("Invalid order status transition current={},requested={}",currentStatus,newStatus);
                throw new IllegalStateException("Invalid status transition");
        }
    }
}
