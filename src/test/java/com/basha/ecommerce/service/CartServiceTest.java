
        package com.basha.ecommerce.service;

import com.basha.ecommerce.dto.AddToCartRequest;
import com.basha.ecommerce.dto.UpdateCartItemRequest;
import com.basha.ecommerce.dto.CartResponse;
import com.basha.ecommerce.entity.Cart;
import com.basha.ecommerce.entity.CartItem;
import com.basha.ecommerce.entity.Product;
import com.basha.ecommerce.entity.User;
import com.basha.ecommerce.enums.Category;
import com.basha.ecommerce.enums.Role;
import com.basha.ecommerce.exception.InsufficientQuantityException;
import com.basha.ecommerce.exception.ItemNotFoundException;
import com.basha.ecommerce.exception.ProductNotFoundException;
import com.basha.ecommerce.repository.CartItemRepository;
import com.basha.ecommerce.repository.CartRepository;
import com.basha.ecommerce.repository.ProductRepository;
import com.basha.ecommerce.repository.UserRepository;
import com.basha.ecommerce.service.CartService;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CartItemRepository cartItemRepository;
    @Mock
    private SecurityContext securityContext;
    @Mock
    private Authentication authentication;
    @Captor
    private ArgumentCaptor<CartItem> cartItemArgumentCaptor;
    @Captor
    private ArgumentCaptor<Cart> cartCaptor;
    @InjectMocks
    private CartService cartService;

    private void mockAuthUser(String email) {
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn(email);
        SecurityContextHolder.setContext(securityContext);
    }
    private User createUser(Long id, String userName, String password, Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail(userName);
        user.setPassword(password);
        user.setRole(role);
        return user;
    }
    private Product createProduct(Long id, String productName, BigDecimal price, Integer quantity, Category category) {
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
    private Cart createCart(Long id, User user) {
        Cart cart = new Cart();
        cart.setId(id);
        cart.setUser(user);
        return cart;
    }

    @Test
    void addToCartShouldAddProductToCartSuccessfully() {
        AddToCartRequest addToCartRequest = new AddToCartRequest(3,1L);
        User user = createUser(1L, "testuser@gmail.com", "password", Role.USER);
        Product product = createProduct(1L, "Test Product", BigDecimal.valueOf(10.0), 5, Category.ELECTRONICS);
        Cart cart = createCart(1L, user);
        CartItem cartItem = createCartItem(1L, cart, 2, product);
        cart.setCartItems(List.of(cartItem));
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartRepository.findByUser(user)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartAndProduct(cart, product)).thenReturn(Optional.of(cartItem));
        when(cartItemRepository.findByCartId(1L)).thenReturn(List.of(cartItem));

        CartResponse cartResponse=  cartService.addToCart(addToCartRequest);

        assertNotNull(cartResponse);

        assertAll(
                ()->assertEquals(5, cartItem.getQuantity()),
                ()->assertEquals(1L, cartResponse.getCartId()),
                ()->assertEquals(1, cartResponse.getItems().size()),
                ()->assertEquals(1L, cartResponse.getItems().get(0).getProductId()),
                ()->assertEquals(5, cartResponse.getItems().get(0).getQuantity())
        );
        verify(userRepository).findByEmail(userName);
        verify(productRepository).findById(1L);
        verify(cartRepository).findByUser(user);
        verify(cartItemRepository).findByCartAndProduct(cart, product);
        verify(cartItemRepository).findByCartId(1L);
        verify(cartItemRepository, never()).save(any());
    }
    @Test
    void  addToCartShouldThrowExceptionWhenUserNotFound() {
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        when(userRepository.findByEmail(userName)).thenReturn(Optional.empty());

        UsernameNotFoundException ex = assertThrows(UsernameNotFoundException.class, () -> {
            cartService.addToCart(new AddToCartRequest(1, 1L));
        });

        assertEquals("Username not found", ex.getMessage());
        verifyNoInteractions(productRepository);
        verifyNoInteractions(cartItemRepository);
        verifyNoInteractions(cartRepository);
    }
    @Test
    void  addToCartShouldThrowExceptionWhenProductNotFound() {
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        User user = createUser(1L, userName, "password", Role.USER);
        when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        ProductNotFoundException ex = assertThrows(ProductNotFoundException.class, () -> {
            cartService.addToCart(new AddToCartRequest(1, 1L));
        });

        assertEquals("Product not found", ex.getMessage());
        verify(userRepository).findByEmail(userName);
        verify(productRepository).findById(1L);
        verifyNoInteractions(cartItemRepository);
        verifyNoInteractions(cartRepository);
    }
    @Test
    void addToCartShouldThrowExceptionWhenInsufficientQuantity() {
        AddToCartRequest addToCartRequest = new AddToCartRequest(7,1L);
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        User user = createUser(1L, userName, "password", Role.USER);
        Product product = createProduct(1L, "Test Product", BigDecimal.valueOf(10.0), 5, Category.ELECTRONICS);
        when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        InsufficientQuantityException ex = assertThrows(InsufficientQuantityException.class, () -> {
            cartService.addToCart(addToCartRequest);
        });

        assertEquals("Insufficient Quantity", ex.getMessage());
        verify(userRepository).findByEmail(userName);
        verify(productRepository).findById(1L);
        verifyNoInteractions(cartItemRepository);
        verifyNoInteractions(cartRepository);
    }
    @Test
    void addToCartShouldReturnNewCartWhenCartNotExist() {
        AddToCartRequest addToCartRequest = new AddToCartRequest(3,1L);
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        User user = createUser(1L, userName, "password", Role.USER);
        Product product = createProduct(1L, "Test Product", BigDecimal.valueOf(10.0), 5, Category.ELECTRONICS);

        when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartRepository.findByUser(user)).thenReturn(Optional.empty());
        when(cartRepository.save(any())).thenAnswer(invocation -> {
            Cart c = invocation.getArgument(0);
            c.setId(1L);
            return c;
        });
        // when saving a new cart item, return the saved item with an id
        when(cartItemRepository.save(any())).thenAnswer(invocation -> {
            CartItem it = invocation.getArgument(0);
            it.setId(1L);
            return it;
        });
        when(cartItemRepository.findByCartId(1L)).thenReturn(List.of());

        CartResponse cartResponse = cartService.addToCart(addToCartRequest);

        assertNotNull(cartResponse);
        verify(userRepository).findByEmail(userName);
        verify(productRepository).findById(1L);
        verify(cartRepository).findByUser(user);
        verify(cartRepository).save(cartCaptor.capture());
        verify(cartItemRepository).save(cartItemArgumentCaptor.capture());
        CartItem captured = cartItemArgumentCaptor.getValue();
        assertAll(
                () -> assertEquals(product, captured.getProduct()),
                () -> assertEquals(3, captured.getQuantity())
        );
        Cart savedCart = cartCaptor.getValue();
        assertEquals(user, savedCart.getUser());
    }
    @Test
    void addToCartShouldCreateCartItemWhenCartItemNotExist() {
        AddToCartRequest addToCartRequest = new AddToCartRequest(3,1L);
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        User user = createUser(1L, userName, "password", Role.USER);
        Product product = createProduct(1L, "Test Product", BigDecimal.valueOf(10.0), 5, Category.ELECTRONICS);
        Cart cart = createCart(1L, user);
        when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartRepository.findByUser(user)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartAndProduct(cart, product)).thenReturn(Optional.empty());
        // when saving a new cart item, return the saved item with an id
        when(cartItemRepository.save(any())).thenAnswer(invocation -> {
            CartItem it = invocation.getArgument(0);
            it.setId(1L);
            return it;
        });
        when(cartItemRepository.findByCartId(1L)).thenReturn(List.of());

        CartResponse cartResponse = cartService.addToCart(addToCartRequest);

        assertNotNull(cartResponse);
        verify(userRepository).findByEmail(userName);
        verify(productRepository).findById(1L);
        verify(cartRepository).findByUser(user);
        verify(cartRepository, never()).save(any());

        verify(cartItemRepository).save(cartItemArgumentCaptor.capture());

        CartItem captured = cartItemArgumentCaptor.getValue();

        assertAll(
                () -> assertEquals(product, captured.getProduct()),
                () -> assertEquals(3, captured.getQuantity()),
                () -> assertEquals(cart, captured.getCart())
        );

    }
    @Test
    void getCartDetails() {
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        User user = createUser(1L, userName, "password", Role.USER);
        Product product = createProduct(1L, "Test Product", BigDecimal.valueOf(10.0), 5, Category.ELECTRONICS);
        Cart cart = createCart(1L, user);
        CartItem cartItem = createCartItem(1L, cart, 2, product);

        when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
        when(cartRepository.findByUser(user)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartId(1L)).thenReturn(List.of(cartItem));

        CartResponse response = cartService.getCartDetails();

        assertNotNull(response);
        assertEquals(1L, response.getCartId());
        assertEquals(1, response.getItems().size());
        assertEquals(BigDecimal.valueOf(20.0), response.getTotal());
        verify(cartRepository).findByUser(user);
        verify(cartItemRepository).findByCartId(1L);
    }

    @Test
    void updateCartItem() {
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        User user = createUser(1L, userName, "password", Role.USER);
        Product product = createProduct(1L, "Test Product", BigDecimal.valueOf(10.0), 10, Category.ELECTRONICS);
        Cart cart = createCart(1L, user);
        CartItem cartItem = createCartItem(1L, cart, 2, product);

        when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
        when(cartItemRepository.findByIdAndCartUser(1L, user)).thenReturn(Optional.of(cartItem));
        when(cartItemRepository.findByCartId(1L)).thenReturn(List.of(cartItem));

        UpdateCartItemRequest updateRequest = new UpdateCartItemRequest(5);
        CartResponse response = cartService.updateCartItem(1L, updateRequest);

        assertNotNull(response);
        assertEquals(5, cartItem.getQuantity());
        assertEquals(BigDecimal.valueOf(50.0), response.getTotal());
        verify(cartItemRepository).findByIdAndCartUser(1L, user);
        verify(cartItemRepository).findByCartId(1L);
    }
    @Test
    void updateCartItemShouldThrowExceptionWhenCartItemNotFound() {
        //Arrange
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        User user = createUser(1L, userName, "password", Role.USER);
        UpdateCartItemRequest updateRequest = new UpdateCartItemRequest(5);

        when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
        when(cartItemRepository.findByIdAndCartUser(1L, user)).thenReturn(Optional.empty());

        //Act
        ItemNotFoundException ex = assertThrows(ItemNotFoundException.class, () -> cartService.updateCartItem(1L, updateRequest));

        //Assert
        assertNotNull(ex);
        assertEquals("Item not found in Cart", ex.getMessage());
        verify(cartItemRepository).findByIdAndCartUser(1L, user);
        verify(cartItemRepository,never()).findByCartId(1L);

    }

    @Test
    void updateCartItemShouldThrowExceptionWhenInsufficientQuantity() {
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        User user = createUser(1L, userName, "password", Role.USER);
        Product product = createProduct(1L, "Test Product", BigDecimal.valueOf(10.0), 10, Category.ELECTRONICS);
        Cart cart = createCart(1L, user);
        CartItem cartItem = createCartItem(1L, cart, 2, product);

        when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
        when(cartItemRepository.findByIdAndCartUser(1L, user)).thenReturn(Optional.of(cartItem));


        UpdateCartItemRequest updateRequest = new UpdateCartItemRequest(15);
        InsufficientQuantityException ex = assertThrows(InsufficientQuantityException.class,()->cartService.updateCartItem(1L, updateRequest));

        assertNotNull(ex);
        assertEquals("Insufficient Quantity", ex.getMessage());
        verify(userRepository).findByEmail(userName);
        verify(cartItemRepository).findByIdAndCartUser(1L, user);
        assertEquals(2, cartItem.getQuantity()); // Ensure quantity remains unchanged
    }
    @Test
    void removeItem() {
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        User user = createUser(1L, userName, "password", Role.USER);
        Product product = createProduct(1L, "Test Product", BigDecimal.valueOf(10.0), 10, Category.ELECTRONICS);
        Cart cart = createCart(1L, user);
        CartItem cartItem = createCartItem(1L, cart, 2, product);

        when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
        when(cartItemRepository.findByIdAndCartUser(1L, user)).thenReturn(Optional.of(cartItem));
        when(cartItemRepository.findByCartId(1L)).thenReturn(List.of());

        CartResponse response = cartService.removeItem(1L);

        assertNotNull(response);
        assertEquals(BigDecimal.ZERO, response.getTotal());
        assertTrue(response.getItems().isEmpty());
        verify(cartItemRepository).delete(cartItem);
        verify(cartItemRepository).findByCartId(1L);
    }
    @Test
    void removeItemShouldThrowExceptionWhenItemNotFound() {
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        User user = createUser(1L, userName, "password", Role.USER);
        Product product = createProduct(1L, "Test Product", BigDecimal.valueOf(10.0), 10, Category.ELECTRONICS);
        Cart cart = createCart(1L, user);
        CartItem cartItem = createCartItem(1L, cart, 2, product);

        when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
        when(cartItemRepository.findByIdAndCartUser(1L, user)).thenReturn(Optional.empty());


        ItemNotFoundException ex = assertThrows(ItemNotFoundException.class,()->cartService.removeItem(1L));

        assertEquals("Item not found in Cart",ex.getMessage());
        verify(cartItemRepository).findByIdAndCartUser(1L, user);
        verify(cartItemRepository,never()).delete(cartItem);
        verify(cartItemRepository,never()).findByCartId(1L);
    }

    @Test
    void clearCart() {
        String userName = "testuser@gmail.com";
        mockAuthUser(userName);
        User user = createUser(1L, userName, "password", Role.USER);
        Cart cart = createCart(1L, user);

        when(userRepository.findByEmail(userName)).thenReturn(Optional.of(user));
        when(cartRepository.findByUser(user)).thenReturn(Optional.of(cart));
        doNothing().when(cartItemRepository).deleteAllByCart(cart);

        CartResponse response = cartService.clearCart();

        assertNotNull(response);
        assertEquals(1L, response.getCartId());
        assertEquals(BigDecimal.ZERO, response.getTotal());
        assertTrue(response.getItems().isEmpty());
        verify(cartItemRepository).deleteAllByCart(cart);
    }
}
