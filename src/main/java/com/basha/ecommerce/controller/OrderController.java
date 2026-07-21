package com.basha.ecommerce.controller;

import com.basha.ecommerce.dto.AdminOrderResponse;
import com.basha.ecommerce.dto.UserOrderResponse;
import com.basha.ecommerce.dto.OrderStatusChangeRequest;
import com.basha.ecommerce.service.OrderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Orders", description = "Order Management APIs")
public class OrderController {

    private final OrderService orderService;
    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/orders")
    public ResponseEntity<UserOrderResponse> placeOrder(){
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.placeOrder());
    }
    @GetMapping("/orders")
    public ResponseEntity<List<UserOrderResponse>> getAllUserOrders(){
        return ResponseEntity.ok(orderService.getUserOrders());
    }
    @GetMapping("/orders/{id}")
    public ResponseEntity<UserOrderResponse> getOrderById(@PathVariable Long id){
        return ResponseEntity.ok(orderService.getOrderById(id));
    }
    @GetMapping("/admin/orders")
    public ResponseEntity<List<AdminOrderResponse>> getAllAdminOrders(){
        return ResponseEntity.ok(orderService.getAllOrders());
    }
    @PatchMapping("/admin/orders/{id}/status")
    public ResponseEntity<AdminOrderResponse> updateOrderById(@PathVariable("id")Long id, @Valid @RequestBody OrderStatusChangeRequest request){
        return ResponseEntity.ok(orderService.updateOrderStatus(id,request));
    }
}
