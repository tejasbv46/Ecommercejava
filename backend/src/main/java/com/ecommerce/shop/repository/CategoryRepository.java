package com.ecommerce.shop.repository;
import com.ecommerce.shop.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CategoryRepository extends JpaRepository<Category,UUID> { Optional<Category> findByNameIgnoreCase(String name); }
