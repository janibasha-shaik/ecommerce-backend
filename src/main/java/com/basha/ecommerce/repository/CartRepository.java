package com.basha.ecommerce.repository;

import com.basha.ecommerce.entity.Cart;
import com.basha.ecommerce.entity.CartItem;
import com.basha.ecommerce.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart,Long> {
    public Optional<Cart> findByUser(User user);

}

