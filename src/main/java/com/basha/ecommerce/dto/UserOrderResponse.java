package com.basha.ecommerce.dto;


import com.basha.ecommerce.enums.OrderStatus;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Builder
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class UserOrderResponse {

    private Long orderId;
    private List<OrderItemResponse> itemResponseList;
    private OrderStatus status;
    private BigDecimal totalAmount;

}
