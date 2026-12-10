package com.ecommerce.shop.service;

import com.ecommerce.shop.api.Api;
import com.ecommerce.shop.domain.*;
import com.ecommerce.shop.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;

@Service
public class AuthService {
    private final AccountRepository accounts; private final RoleRepository roles; private final CartRepository carts; private final PasswordEncoder passwords; private final JwtEncoder encoder; private final String issuer; private final Duration lifetime;
    public AuthService(AccountRepository accounts,RoleRepository roles,CartRepository carts,PasswordEncoder passwords,JwtEncoder encoder,@Value("${app.jwt.issuer}") String issuer,@Value("${app.jwt.expiration}") Duration lifetime){this.accounts=accounts;this.roles=roles;this.carts=carts;this.passwords=passwords;this.encoder=encoder;this.issuer=issuer;this.lifetime=lifetime;}
    @Transactional public Api.AuthView register(Api.RegisterRequest req){String email=req.email().trim().toLowerCase(Locale.ROOT);if(accounts.existsByEmailIgnoreCase(email))throw new ResponseStatusException(HttpStatus.CONFLICT,"An account with this email already exists");Role customer=roles.findByName(RoleName.CUSTOMER).orElseThrow();Account a=accounts.save(new Account(req.name().trim(),email,passwords.encode(req.password()),customer));carts.save(new Cart(a));return token(a);}
    @Transactional(readOnly=true) public Api.AuthView login(Api.LoginRequest req){Account a=accounts.findByEmailIgnoreCase(req.email().trim()).filter(u->passwords.matches(req.password(),u.getPasswordHash())).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Email or password is incorrect"));return token(a);}
    private Api.AuthView token(Account a){Instant now=Instant.now(),expires=now.plus(lifetime);JwtClaimsSet claims=JwtClaimsSet.builder().issuer(issuer).issuedAt(now).expiresAt(expires).subject(a.getEmail()).claim("roles",a.getRoles().stream().map(r->r.getName().name()).toList()).claim("uid",a.getId().toString()).build();String jwt=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();return new Api.AuthView(jwt,"Bearer",expires,com.ecommerce.shop.api.Views.user(a));}
}
