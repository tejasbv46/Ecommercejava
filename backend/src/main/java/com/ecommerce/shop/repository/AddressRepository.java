package com.ecommerce.shop.repository;
import com.ecommerce.shop.domain.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface AddressRepository extends JpaRepository<Address,UUID> { List<Address> findAllByOwnerIdOrderByIdDesc(UUID ownerId); Optional<Address> findByIdAndOwnerId(UUID id,UUID ownerId); }
