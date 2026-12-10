package com.ecommerce.shop.controller;
import com.ecommerce.shop.api.Api;
import com.ecommerce.shop.service.AddressService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/addresses")
public class AddressController {
    private final AddressService addresses; public AddressController(AddressService addresses){this.addresses=addresses;}
    @GetMapping public List<Api.AddressView> list(Authentication auth){return addresses.list(auth.getName());}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public Api.AddressView add(Authentication auth,@Valid @RequestBody Api.AddressRequest req){return addresses.add(auth.getName(),req);}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(Authentication auth,@PathVariable UUID id){addresses.delete(auth.getName(),id);}
}
