package com.ecommerce.shop.controller;
import com.ecommerce.shop.api.Api;
import com.ecommerce.shop.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/admin")
public class AdminController {
    private final OrderService orders; public AdminController(OrderService orders){this.orders=orders;}
    @GetMapping("/orders") public List<Api.OrderView> orders(){return orders.allOrders();}
    @PatchMapping("/orders/{id}/status") public Api.OrderView status(@PathVariable UUID id,@Valid @RequestBody Api.StatusRequest req){return orders.updateStatus(id,req.status());}
    @GetMapping("/customers") public List<Api.UserView> customers(){return orders.customers();}
    @GetMapping("/dashboard") public Api.DashboardView dashboard(){return orders.dashboard();}
}
