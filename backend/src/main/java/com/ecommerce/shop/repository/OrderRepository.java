package com.ecommerce.shop.repository;
import com.ecommerce.shop.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface OrderRepository extends JpaRepository<PurchaseOrder,UUID> {
    @Query("select distinct o from PurchaseOrder o left join fetch o.items where o.owner.id=:ownerId order by o.createdAt desc") List<PurchaseOrder> findHistory(@Param("ownerId") UUID ownerId);
    @Query("select distinct o from PurchaseOrder o left join fetch o.items order by o.createdAt desc") List<PurchaseOrder> findAllWithItems();
    @Query("select distinct o from PurchaseOrder o left join fetch o.items where o.id=:id") Optional<PurchaseOrder> findWithItems(@Param("id") UUID id);
    Optional<PurchaseOrder> findByOwnerIdAndIdempotencyKey(UUID ownerId,String idempotencyKey);
    long countByStatus(OrderStatus status);
}
