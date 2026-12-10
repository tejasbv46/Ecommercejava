package com.ecommerce.shop.service;

import com.ecommerce.shop.api.*;
import com.ecommerce.shop.domain.*;
import com.ecommerce.shop.repository.AddressRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
@Service
public class AddressService {
    private final AccountService accountService;private final AddressRepository addresses;
    public AddressService(AccountService accountService,AddressRepository addresses){this.accountService=accountService;this.addresses=addresses;}
    @Transactional(readOnly=true) public List<Api.AddressView> list(String email){return addresses.findAllByOwnerIdOrderByIdDesc(accountService.byEmail(email).getId()).stream().map(Views::address).toList();}
    @Transactional public Api.AddressView add(String email,Api.AddressRequest r){Account owner=accountService.byEmail(email);return Views.address(addresses.save(new Address(owner,r.recipient().trim(),r.line1().trim(),r.line2(),r.city().trim(),r.state().trim(),r.postalCode().trim(),r.country().trim())));}
    @Transactional public void delete(String email,UUID id){Address a=addresses.findByIdAndOwnerId(id,accountService.byEmail(email).getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Address not found"));addresses.delete(a);}
}
