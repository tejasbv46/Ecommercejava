package com.ecommerce.shop.config;

import com.ecommerce.shop.domain.*;
import com.ecommerce.shop.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.math.BigDecimal;
import java.util.*;

@Configuration
public class BootstrapData {
    @Bean ApplicationRunner seed(AccountRepository accounts,RoleRepository roles,CategoryRepository categories,ProductRepository products,PasswordEncoder encoder,
        @Value("${app.admin.email}") String adminEmail,@Value("${app.admin.password}") String adminPassword,@Value("${app.admin.name}") String adminName){
        return args->{roles.findByName(RoleName.CUSTOMER).orElseGet(()->roles.save(new Role(RoleName.CUSTOMER)));Role admin=roles.findByName(RoleName.ADMIN).orElseGet(()->roles.save(new Role(RoleName.ADMIN)));accounts.findByEmailIgnoreCase(adminEmail).orElseGet(()->accounts.save(new Account(adminName,adminEmail.toLowerCase(Locale.ROOT),encoder.encode(adminPassword),admin)));
            if(categories.count()==0){Category daily=categories.save(new Category("Everyday","Useful things for every day"));Category tech=categories.save(new Category("Technology","Thoughtful tech for work and home"));Category home=categories.save(new Category("Home","Comfort and utility for your space"));
                if(products.count()==0){products.saveAll(List.of(
                    new Product("Everyday Canvas Tote","A sturdy cotton canvas carryall with an inside pocket.",new BigDecimal("34.00"),new BigDecimal("28.00"),"Common Goods","https://images.unsplash.com/photo-1590874103328-eac38a683ce7?auto=format&fit=crop&w=900&q=85",48,daily),
                    new Product("Soft Knit Throw","A textured throw for the sofa, reading chair, or slow mornings.",new BigDecimal("72.00"),null,"Hearth","https://images.unsplash.com/photo-1600210492486-724fe5c67fb0?auto=format&fit=crop&w=900&q=85",24,home),
                    new Product("Studio Headphones","Comfortable over-ear headphones with clear, balanced sound.",new BigDecimal("128.00"),new BigDecimal("112.00"),"North Audio","https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=900&q=85",18,tech),
                    new Product("Ceramic Desk Lamp","A warm, adjustable lamp with a handmade ceramic base.",new BigDecimal("96.00"),null,"Hearth","https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=900&q=85",16,home),
                    new Product("Everyday Sneakers","Lightweight low-top sneakers with a flexible natural rubber sole.",new BigDecimal("89.00"),new BigDecimal("74.00"),"Fieldwork","https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=900&q=85",30,daily),
                    new Product("Insulated Bottle","A double-wall bottle that keeps drinks cold through the day.",new BigDecimal("42.00"),null,"Common Goods","https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=900&q=85",60,daily)
                ));}
            }
        };
    }
}
