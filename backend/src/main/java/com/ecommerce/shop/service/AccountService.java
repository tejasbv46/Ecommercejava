package com.ecommerce.shop.service;
import com.ecommerce.shop.domain.Account;
import com.ecommerce.shop.repository.AccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
@Service
public class AccountService {
    private final AccountRepository accounts; public AccountService(AccountRepository accounts){this.accounts=accounts;}
    @Transactional(readOnly=true) public Account byEmail(String email){return accounts.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Account not found"));}
}
