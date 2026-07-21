package com.basha.ecommerce.dto;


import com.basha.ecommerce.entity.Product;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Builder
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class CartItemResponse {

    private long cartItemId;
    private long productId;
    private BigDecimal unitPrice;
    private String productName;
    private Integer quantity;
    private BigDecimal subTotal;
}
