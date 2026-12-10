package com.ecommerce.shop.controller;
import com.ecommerce.shop.api.Api;
import com.ecommerce.shop.api.Views;
import com.ecommerce.shop.service.AccountService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/profile")
public class ProfileController {
    private final AccountService accounts; public ProfileController(AccountService accounts){this.accounts=accounts;}
    @GetMapping public Api.UserView profile(Authentication auth){return Views.user(accounts.byEmail(auth.getName()));}
}
