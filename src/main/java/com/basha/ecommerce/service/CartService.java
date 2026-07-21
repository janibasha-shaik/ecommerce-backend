package com.basha.ecommerce.service;


import com.basha.ecommerce.dto.AddToCartRequest;
import com.basha.ecommerce.dto.CartItemResponse;
import com.basha.ecommerce.dto.CartResponse;
import com.basha.ecommerce.dto.UpdateCartItemRequest;
import com.basha.ecommerce.entity.Cart;
import com.basha.ecommerce.entity.CartItem;
import com.basha.ecommerce.entity.Product;
import com.basha.ecommerce.entity.User;
import com.basha.ecommerce.exception.InsufficientQuantityException;
import com.basha.ecommerce.exception.ItemNotFoundException;
import com.basha.ecommerce.exception.ProductNotFoundException;
import com.basha.ecommerce.repository.CartItemRepository;
import com.basha.ecommerce.repository.CartRepository;
import com.basha.ecommerce.repository.ProductRepository;
import com.basha.ecommerce.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    public CartService(CartRepository cartRepository, CartItemRepository cartItemRepository,UserRepository userRepository,ProductRepository productRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;

    }

    private User getCurrentAuthUser() {
        String userName = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(userName).orElseThrow(()->new UsernameNotFoundException("Username not found"));
    }
    @Transactional
    public CartResponse addToCart(AddToCartRequest addToCartRequest) {
        User user = getCurrentAuthUser();

        Product product = productRepository.findById(addToCartRequest.getProductId())
                .orElseThrow(()->
                        new ProductNotFoundException("Product not found"));


            if(addToCartRequest.getQuantity()>product.getStockQuantity() ){
                log.warn("Requested quantity is greater than stock quantity, user={},productId={},requestedQuantity={},availableQuantity={}",user.getEmail(),addToCartRequest.getProductId(),addToCartRequest.getQuantity(),product.getStockQuantity());
                throw new InsufficientQuantityException("Insufficient Quantity");
            }
        Cart cart = cartRepository.findByUser(user)
                .orElseGet(() -> {
                    Cart newCart = new Cart();
                    newCart.setUser(user);
                    return cartRepository.save(newCart);
                });

        Optional<CartItem> optionalCartItem = cartItemRepository.findByCartAndProduct(cart,product);
        CartItem cartItem;

        if(optionalCartItem.isPresent()){
             cartItem = optionalCartItem.get();
             Integer newQuantity = cartItem.getQuantity() + addToCartRequest.getQuantity();
            if(newQuantity > product.getStockQuantity()){
                log.warn("Requested quantity is greater than stock quantity, user={},cartItemId={},requestedQuantity={},availableQuantity={}",user.getEmail(),cartItem.getId(),newQuantity,product.getStockQuantity());
                throw new InsufficientQuantityException("Insufficient Quantity");
            }

                cartItem.setQuantity(newQuantity);



        }else{
             cartItem = new CartItem();
            cartItem.setProduct(product);
            cartItem.setQuantity(addToCartRequest.getQuantity());
            cartItem.setCart(cart);
             cartItemRepository.save(cartItem);
        }
        log.info("Product added to cart user={},productId={},quantity={}",user.getEmail(),product.getId(),addToCartRequest.getQuantity());
        return convertToCartResponse(cart);
    }

    @Transactional
    public CartResponse getCartDetails() {
        User user =  getCurrentAuthUser();
        Optional<Cart> cart = cartRepository.findByUser(user);
        if(cart.isEmpty()){
          return CartResponse.builder()
                  .cartId(null)
                  .total(BigDecimal.ZERO)
                  .items(new ArrayList<>())
                  .build();

        }
    return  convertToCartResponse(cart.get());
    }
    @Transactional
    public CartResponse updateCartItem(Long cartItemId,UpdateCartItemRequest  updateCartItemRequest) {
        User user = getCurrentAuthUser();

        CartItem cartItem = cartItemRepository.findByIdAndCartUser(cartItemId, user)
                .orElseThrow(() ->
                        new ItemNotFoundException("Item not found in Cart")
                );
        if(updateCartItemRequest.getQuantity()<=0){
            return removeCartItem(cartItem);
        }
        Integer productQuantity =  cartItem.getProduct().getStockQuantity();
        if(updateCartItemRequest.getQuantity()>productQuantity){
            log.warn("Requested quantity is greater than stock quantity, user={},cartItemId={},requestedQuantity={},availableQuantity={}",user.getEmail(),cartItemId,updateCartItemRequest.getQuantity(),productQuantity);
            throw new InsufficientQuantityException("Insufficient Quantity");
        }


        cartItem.setQuantity(updateCartItemRequest.getQuantity());

        Cart cart = cartItem.getCart();
        log.info("Cart item updated user={},productId={},quantity={}",user.getEmail(),cartItem.getProduct().getId(),updateCartItemRequest.getQuantity());
        return convertToCartResponse(cart);

    }
    @Transactional
    public CartResponse removeItem(Long cartItemId){
        User user =getCurrentAuthUser();
        CartItem cartItem = cartItemRepository.findByIdAndCartUser(cartItemId,user)
                .orElseThrow(()->
                        new ItemNotFoundException("Item not found in Cart")
                );
        log.info("CartItem removed user={},productId={},cartItemId={}",user.getEmail(),cartItem.getProduct().getId(),cartItem.getId());
        return removeCartItem(cartItem);

    }

    private CartResponse removeCartItem(CartItem cartItem) {
        Cart cart = cartItem.getCart();
        cartItemRepository.delete(cartItem);
        return convertToCartResponse(cart);
    }
    @Transactional
    public CartResponse clearCart(){
        User user = getCurrentAuthUser();
        Optional<Cart> cartOptional = cartRepository.findByUser(user);
        if(cartOptional.isEmpty()){
            return CartResponse.builder()
                    .cartId(null)
                    .total(BigDecimal.ZERO)
                    .items(new ArrayList<>())
                    .build();
        }
       Cart cart= cartOptional.get();
        cartItemRepository.deleteAllByCart(cart);
        log.info("Cart removed user={},cartId={}",user.getEmail(),cart.getId());
        return CartResponse
                .builder()
                .cartId(cart.getId())
                .total(BigDecimal.ZERO)
                .items(new ArrayList<>())
                .build();
    }
    private CartItemResponse convertToItemResponse(CartItem item){
        return CartItemResponse.builder()
                .productId(item.getProduct().getId())
                .productName(item.getProduct().getName())
                .unitPrice(item.getProduct().getPrice())
                .subTotal(item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .cartItemId(item.getId())
                .quantity(item.getQuantity())
                .build();
    }
    private CartResponse convertToCartResponse(Cart cart){

        BigDecimal cartTotal = BigDecimal.ZERO;
        List<CartItem> items =cartItemRepository.findByCartId(cart.getId());
        List<CartItemResponse> itemsResponse = new ArrayList<>();
        for(CartItem item: items){
            CartItemResponse response = convertToItemResponse(item);
            itemsResponse.add(response);

            cartTotal = cartTotal.add(response.getSubTotal());
        }
  return CartResponse.builder()
                .cartId(cart.getId())
                .total(cartTotal)
                .items(itemsResponse)
                .build();


    }
}
