package com.basha.ecommerce.repository;

import com.basha.ecommerce.entity.Order;
import com.basha.ecommerce.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order,Long> {

    @Query("""
       Select distinct o from Order o
             left join fetch  o.items
                     where o.user=:user
     """)
    List<Order> findAllByUser(@Param("user") User user);
    @Query("""
Select distinct o from Order o
left join fetch o.items

where o.id=:id and o.user=:user
""")
    Optional<Order> findByIdAndUser(@Param("id")Long id, @Param("user")User user);

@Query("""
Select distinct o from Order o
left join fetch o.user
left join fetch o.items
where o.id=:id
""")
Optional<Order> findByIdWithUser(@Param("id")Long id);


@Query("""
Select distinct o from Order o
left join fetch o.user
left join fetch o.items
""")
List<Order> findAllWithUser();
}
