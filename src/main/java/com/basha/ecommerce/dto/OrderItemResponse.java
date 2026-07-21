package com.basha.ecommerce.dto;


import lombok.*;

import java.math.BigDecimal;

@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemResponse {

    private String productName;
    private Integer quantity;
    private BigDecimal price;
    private BigDecimal subtotal;

}
