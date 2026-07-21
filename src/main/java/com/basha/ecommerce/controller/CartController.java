package com.basha.ecommerce.controller;


import com.basha.ecommerce.dto.AddToCartRequest;
import com.basha.ecommerce.dto.CartResponse;
import com.basha.ecommerce.dto.UpdateCartItemRequest;
import com.basha.ecommerce.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@Tag(
        name = "Shopping Cart",
        description = "Shopping cart APIs"
)
public class CartController {

    private final CartService cartService;
    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @PostMapping
    @Operation(
            summary = "Add product to cart",
            description = "Adds a product to the shopping cart."
    )
    public ResponseEntity<CartResponse> addProductToCart(@Valid @RequestBody AddToCartRequest addToCartRequest){
        CartResponse cartResponse = cartService.addToCart(addToCartRequest);
        return ResponseEntity.ok(cartResponse);
    }
    @GetMapping
    @Operation(
            summary = "Get cart details",
            description = "Returns the details of the shopping cart."
    )
    public ResponseEntity<CartResponse> getCart(){
        CartResponse cartResponse = cartService.getCartDetails();
        return ResponseEntity.ok(cartResponse);
    }

    @PutMapping("/items/{cartItemId}")
    @Operation(
            summary = "Update product in cart",
            description = "Updates the quantity of a product in the shopping cart."
    )
    public ResponseEntity<CartResponse> updateProductInCart(@PathVariable Long cartItemId, @Valid @RequestBody UpdateCartItemRequest updateCartItemRequest){
        CartResponse cartResponse = cartService.updateCartItem(cartItemId,updateCartItemRequest);
        return ResponseEntity.ok(cartResponse);
    }
    @DeleteMapping("/items/{cartItemId}")
    @Operation(
            summary = "Remove product from cart",
            description = "Removes a product from the shopping cart."
    )
    public ResponseEntity<CartResponse> deleteCartItem(@PathVariable Long cartItemId){
        CartResponse cartResponse = cartService.removeItem(cartItemId);
        return  ResponseEntity.ok(cartResponse);
    }
    @DeleteMapping("/items")
    @Operation(
            summary = "Clear cart",
            description = "Removes all products from the shopping cart."
    )
    public ResponseEntity<CartResponse> deleteAllCartItem(){
        CartResponse cartResponse = cartService.clearCart();
        return ResponseEntity.ok(cartResponse);
    }
}
