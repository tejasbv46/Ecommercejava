package com.ecommerce.shop.service;

import com.ecommerce.shop.api.*;
import com.ecommerce.shop.domain.*;
import com.ecommerce.shop.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class MockPaymentService {
    private final PaymentRepository payments; private final ProductRepository products; private final CartRepository carts; private final OrderRepository orders; private final AccountService accounts;
    public MockPaymentService(PaymentRepository payments,ProductRepository products,CartRepository carts,OrderRepository orders,AccountService accounts){this.payments=payments;this.products=products;this.carts=carts;this.orders=orders;this.accounts=accounts;}
    @Transactional(readOnly=true) public Api.PaymentView initiate(String email,UUID orderId){PurchaseOrder o=orders.findWithItems(orderId).filter(x->x.getOwner().getEmail().equalsIgnoreCase(email)).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found"));return payments.findByOrderId(o.getId()).map(Views::payment).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Payment not found"));}
    @Transactional(readOnly=true) public Api.PaymentView get(String email,UUID id){Account owner=accounts.byEmail(email);Payment p=payments.findById(id).filter(x->x.getOrder().getOwner().getId().equals(owner.getId())).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Payment not found"));return Views.payment(p);}
    @Transactional public Api.PaymentView process(String email,UUID id,PaymentStatus requested){
        if(requested==PaymentStatus.REFUNDED)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Refunds are created only by order cancellation");
        Payment p=payments.lockById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Payment not found"));PurchaseOrder order=p.getOrder();if(!order.getOwner().getEmail().equalsIgnoreCase(email))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Payment not found");
        if(p.getStatus()!=PaymentStatus.PENDING)return Views.payment(p); // repeated callback: no second stock or cart mutation
        if(requested==PaymentStatus.PENDING)return Views.payment(p);
        if(requested==PaymentStatus.SUCCESS){p.setStatus(PaymentStatus.SUCCESS);order.setStatus(OrderStatus.CONFIRMED);clearPurchasedCart(order);}
        else {p.setStatus(PaymentStatus.FAILED);order.setStatus(OrderStatus.CANCELLED);restore(order);}
        return Views.payment(p);
    }
    private void clearPurchasedCart(PurchaseOrder order){carts.lockByOwnerId(order.getOwner().getId());carts.findForOwner(order.getOwner().getId()).ifPresent(cart->{Set<UUID> purchased=new HashSet<>();order.getItems().forEach(i->purchased.add(i.getProductId()));cart.getItems().removeIf(line->purchased.contains(line.getProduct().getId()));});}
    private void restore(PurchaseOrder order){Map<UUID,Product> found=new HashMap<>();products.lockAllByIds(order.getItems().stream().map(OrderLine::getProductId).toList()).forEach(p->found.put(p.getId(),p));for(OrderLine line:order.getItems()){Product product=found.get(line.getProductId());if(product!=null)product.changeStock(line.getQuantity());}}
}
