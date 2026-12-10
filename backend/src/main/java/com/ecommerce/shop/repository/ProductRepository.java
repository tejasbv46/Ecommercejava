package com.ecommerce.shop.repository;
import com.ecommerce.shop.domain.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface ProductRepository extends JpaRepository<Product,UUID> {
    @Query("select p from Product p join p.category c where p.status = :status and (:q is null or lower(p.name) like lower(concat('%',:q,'%')) or lower(p.description) like lower(concat('%',:q,'%')) or lower(coalesce(p.brand,'')) like lower(concat('%',:q,'%'))) and (:category is null or c.id = :category) and (:minPrice is null or coalesce(p.discountPrice,p.price) >= :minPrice) and (:maxPrice is null or coalesce(p.discountPrice,p.price) <= :maxPrice)")
    Page<Product> search(@Param("q") String q,@Param("category") UUID category,@Param("minPrice") java.math.BigDecimal minPrice,@Param("maxPrice") java.math.BigDecimal maxPrice,@Param("status") ProductStatus status,Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select p from Product p where p.id in :ids order by p.id") List<Product> lockAllByIds(@Param("ids") Collection<UUID> ids);
    boolean existsByCategoryId(UUID categoryId);
    long countByStatus(ProductStatus status);
}
