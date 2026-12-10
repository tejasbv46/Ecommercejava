package com.ecommerce.shop.service;

import com.ecommerce.shop.api.*;
import com.ecommerce.shop.domain.*;
import com.ecommerce.shop.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;

@Service
public class CartService {
    private final AccountService accountService; private final CartRepository carts; private final ProductRepository products;
    public CartService(AccountService accountService,CartRepository carts,ProductRepository products){this.accountService=accountService;this.carts=carts;this.products=products;}
    private Cart cart(String email){Account a=accountService.byEmail(email);carts.lockByOwnerId(a.getId());return carts.findForOwner(a.getId()).orElseGet(()->carts.save(new Cart(a)));}
    @Transactional(readOnly=true) public Api.CartView view(String email){return map(carts.findForOwner(accountService.byEmail(email).getId()).orElse(null));}
    @Transactional public Api.CartView add(String email,Api.CartAdd req){Cart c=cart(email);Product p=products.findById(req.productId()).filter(x->x.getStatus()==ProductStatus.ACTIVE).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found"));int current=c.getItems().stream().filter(i->i.getProduct().getId().equals(p.getId())).mapToInt(CartLine::getQuantity).sum();if(current+req.quantity()>p.getStock())throw new ResponseStatusException(HttpStatus.CONFLICT,"Requested quantity exceeds available stock");c.add(p,req.quantity());return map(c);}
    @Transactional public Api.CartView update(String email,UUID lineId,Api.CartQuantity req){Cart c=cart(email);CartLine line=c.getItems().stream().filter(i->i.getId().equals(lineId)).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Cart item not found"));if(req.quantity()>line.getProduct().getStock())throw new ResponseStatusException(HttpStatus.CONFLICT,"Requested quantity exceeds available stock");c.setQuantity(lineId,req.quantity());return map(c);}
    @Transactional public Api.CartView remove(String email,UUID lineId){Cart c=cart(email);if(c.getItems().stream().noneMatch(i->i.getId().equals(lineId)))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Cart item not found");c.remove(lineId);return map(c);}
    @Transactional public Api.CartView clear(String email){Cart c=cart(email);c.clear();return map(c);}
    private Api.CartView map(Cart c){if(c==null)return new Api.CartView(List.of(),BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO);List<Api.CartItemView> rows=new ArrayList<>();BigDecimal subtotal=BigDecimal.ZERO,savings=BigDecimal.ZERO;for(CartLine line:c.getItems()){Product p=line.getProduct();BigDecimal unit=p.effectivePrice(),list=p.getPrice(),amount=unit.multiply(BigDecimal.valueOf(line.getQuantity()));subtotal=subtotal.add(amount);savings=savings.add(list.subtract(unit).multiply(BigDecimal.valueOf(line.getQuantity())));rows.add(new Api.CartItemView(line.getId(),p.getId(),p.getName(),p.getImageUrl(),line.getQuantity(),unit,list,amount,p.getStock()));}return new Api.CartView(rows,subtotal,savings,subtotal);}
}
