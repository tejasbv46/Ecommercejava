package com.ecommerce.shop.service;

import com.ecommerce.shop.api.*;
import com.ecommerce.shop.domain.*;
import com.ecommerce.shop.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class OrderService {
    private final AccountRepository accounts; private final CartRepository carts; private final AddressRepository addresses; private final ProductRepository products; private final OrderRepository orders; private final PaymentRepository payments;
    public OrderService(AccountRepository accounts,CartRepository carts,AddressRepository addresses,ProductRepository products,OrderRepository orders,PaymentRepository payments){this.accounts=accounts;this.carts=carts;this.addresses=addresses;this.products=products;this.orders=orders;this.payments=payments;}
    @Transactional public Api.OrderView checkout(String email,UUID addressId,String key){
        if(key==null||key.trim().length()<8||key.trim().length()>100)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Supply an Idempotency-Key header between 8 and 100 characters");
        Account owner=accounts.lockByEmail(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Account not found"));
        Optional<PurchaseOrder> prior=orders.findByOwnerIdAndIdempotencyKey(owner.getId(),key.trim());if(prior.isPresent())return Views.order(orders.findWithItems(prior.get().getId()).orElseThrow(),payments);
        Cart cart=carts.lockByOwnerId(owner.getId()).flatMap(c->carts.findForOwner(owner.getId())).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Your cart is empty"));
        if(cart.getItems().isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Your cart is empty");
        Address address=addresses.findByIdAndOwnerId(addressId,owner.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose one of your saved delivery addresses"));
        Map<UUID,Integer> wanted=new HashMap<>();cart.getItems().forEach(i->wanted.merge(i.getProduct().getId(),i.getQuantity(),Integer::sum));
        List<Product> locked=products.lockAllByIds(wanted.keySet());if(locked.size()!=wanted.size())throw new ResponseStatusException(HttpStatus.CONFLICT,"A cart product is no longer available");
        Map<UUID,Product> byId=new HashMap<>();locked.forEach(p->byId.put(p.getId(),p));
        for(var item:wanted.entrySet()){Product p=byId.get(item.getKey());if(p.getStatus()!=ProductStatus.ACTIVE)throw new ResponseStatusException(HttpStatus.CONFLICT,p.getName()+" is no longer available");if(p.getStock()<item.getValue())throw new ResponseStatusException(HttpStatus.CONFLICT,"Not enough stock for "+p.getName());}
        BigDecimal total=BigDecimal.ZERO;for(var item:wanted.entrySet())total=total.add(byId.get(item.getKey()).effectivePrice().multiply(BigDecimal.valueOf(item.getValue())));
        String number="ORD-"+LocalDate.now().toString().replace("-","")+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase(Locale.ROOT);
        PurchaseOrder order=orders.save(new PurchaseOrder(number,owner,key.trim(),total,address.snapshot()));
        for(var item:wanted.entrySet()){Product p=byId.get(item.getKey());p.changeStock(-item.getValue());order.addItem(p,item.getValue(),p.effectivePrice());}
        orders.flush();Payment payment=payments.save(new Payment(order,"MOCK-"+UUID.randomUUID().toString().toUpperCase(Locale.ROOT),total));
        return Views.order(order,payments);
    }
    @Transactional(readOnly=true) public List<Api.OrderView> history(String email){Account owner=accounts.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Account not found"));return orders.findHistory(owner.getId()).stream().map(o->Views.order(o,payments)).toList();}
    @Transactional(readOnly=true) public Api.OrderView get(String email,UUID id){Account owner=accounts.findByEmailIgnoreCase(email).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Account not found"));PurchaseOrder o=orders.findWithItems(id).filter(x->x.getOwner().getId().equals(owner.getId())).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found"));return Views.order(o,payments);}
    @Transactional public Api.OrderView cancel(String email,UUID id){
        Payment payment=payments.lockByOrderId(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found"));PurchaseOrder order=payment.getOrder();
        if(!order.getOwner().getEmail().equalsIgnoreCase(email))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found");
        if(order.getStatus()==OrderStatus.CANCELLED) return Views.order(order,payments);
        if(order.getStatus()!=OrderStatus.PENDING&&order.getStatus()!=OrderStatus.CONFIRMED)throw new ResponseStatusException(HttpStatus.CONFLICT,"This order can no longer be cancelled");
        restore(order);order.setStatus(OrderStatus.CANCELLED);payment.setStatus(payment.getStatus()==PaymentStatus.SUCCESS?PaymentStatus.REFUNDED:PaymentStatus.FAILED);return Views.order(order,payments);
    }
    private void restore(PurchaseOrder order){List<UUID> ids=order.getItems().stream().map(OrderLine::getProductId).toList();Map<UUID,Product> found=new HashMap<>();products.lockAllByIds(ids).forEach(p->found.put(p.getId(),p));for(OrderLine line:order.getItems()){Product p=found.get(line.getProductId());if(p!=null)p.changeStock(line.getQuantity());}}
    @Transactional(readOnly=true) public List<Api.OrderView> allOrders(){return orders.findAllWithItems().stream().map(o->Views.order(o,payments)).toList();}
    @Transactional public Api.OrderView updateStatus(UUID id,OrderStatus next){Payment p=payments.lockByOrderId(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found"));PurchaseOrder o=p.getOrder();boolean valid=switch(o.getStatus()){case CONFIRMED->next==OrderStatus.PROCESSING;case PROCESSING->next==OrderStatus.SHIPPED;case SHIPPED->next==OrderStatus.DELIVERED;default->false;};if(!valid)throw new ResponseStatusException(HttpStatus.CONFLICT,"Order status transition is not allowed");o.setStatus(next);return Views.order(o,payments);}
    @Transactional(readOnly=true) public List<Api.UserView> customers(){return accounts.findAll().stream().filter(a->a.getRoles().stream().anyMatch(r->r.getName()==RoleName.CUSTOMER)).map(Views::user).toList();}
    @Transactional(readOnly=true) public Api.DashboardView dashboard(){return new Api.DashboardView(accounts.countByRole(RoleName.CUSTOMER),products.countByStatus(ProductStatus.ACTIVE),orders.count(),orders.countByStatus(OrderStatus.PENDING),payments.sumSuccessful());}
}
