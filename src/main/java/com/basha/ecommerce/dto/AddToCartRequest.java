package com.basha.ecommerce.dto;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddToCartRequest {

    @Min(value=1,message = "Quantity must be greater than zero")
    Integer quantity;
    @NotNull(message = "Product id is required")
    Long productId;
}
