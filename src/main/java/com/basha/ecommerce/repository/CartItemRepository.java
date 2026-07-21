package com.basha.ecommerce.repository;

import com.basha.ecommerce.entity.Cart;
import com.basha.ecommerce.entity.CartItem;
import com.basha.ecommerce.entity.Product;
import com.basha.ecommerce.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    Optional<CartItem> findByCartAndProduct(Cart cart, Product product);

    List<CartItem> findByCartId(Long cartId);
    @Query("""
Select ci from CartItem ci
left join fetch ci.product p
where ci.id=:id and ci.cart.user=:user
""")
    Optional<CartItem> findByIdAndCartUser(Long id, User user);
    void deleteAllByCart(Cart cart);
    @Query("""
Select ci from CartItem ci
join fetch ci.product
where ci.cart=:cart

""")
    List<CartItem> findByCartAndWithProduct(@Param("cart")Cart cart);
}
