package com.ecommerce.shop.repository;
import com.ecommerce.shop.domain.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.*;
public interface AccountRepository extends JpaRepository<Account,UUID> {
    Optional<Account> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    @Query("select count(distinct a) from Account a join a.roles r where r.name=:role") long countByRole(@Param("role") com.ecommerce.shop.domain.RoleName role);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select a from Account a where lower(a.email)=lower(:email)") Optional<Account> lockByEmail(@Param("email") String email);
}
