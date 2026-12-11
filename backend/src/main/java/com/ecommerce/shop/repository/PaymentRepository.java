package com.ecommerce.shop.repository;
import com.ecommerce.shop.domain.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface PaymentRepository extends JpaRepository<Payment,UUID> {
    Optional<Payment> findByOrderId(UUID orderId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select p from Payment p join fetch p.order where p.id=:id") Optional<Payment> lockById(@Param("id") UUID id);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select p from Payment p join fetch p.order where p.order.id=:orderId") Optional<Payment> lockByOrderId(@Param("orderId") UUID orderId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select p from Payment p join fetch p.order where p.gatewayOrderId=:gatewayOrderId") Optional<Payment> lockByGatewayOrderId(@Param("gatewayOrderId") String gatewayOrderId);
    @Query("select coalesce(sum(p.amount),0) from Payment p where p.status=com.ecommerce.shop.domain.PaymentStatus.SUCCESS") java.math.BigDecimal sumSuccessful();
}
