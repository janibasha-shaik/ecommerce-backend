package com.basha.ecommerce.dto;

import com.basha.ecommerce.enums.Category;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProductRequest {
    @NotBlank
    @Size(max = 255)
    private String name;
    @Size(max = 1000)
    private String description;
    @NotNull
    private Category category;
    @PositiveOrZero
    @NotNull
    private Integer stockQuantity;
    @Positive
    @NotNull
    private BigDecimal price;
}
