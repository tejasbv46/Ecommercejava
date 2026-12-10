package com.ecommerce.shop.repository;
import com.ecommerce.shop.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface RoleRepository extends JpaRepository<Role,UUID> { Optional<Role> findByName(RoleName name); }
