package com.ecommerce.shop.repository;
import com.ecommerce.shop.domain.Cart;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface CartRepository extends JpaRepository<Cart,UUID> {
    @Query("select distinct c from Cart c left join fetch c.items i left join fetch i.product p left join fetch p.category where c.owner.id=:ownerId") Optional<Cart> findForOwner(@Param("ownerId") UUID ownerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select c from Cart c where c.owner.id=:ownerId") Optional<Cart> lockByOwnerId(@Param("ownerId") UUID ownerId);
}
