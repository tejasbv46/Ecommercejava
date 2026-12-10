package com.ecommerce.shop.domain;

import jakarta.persistence.*;
import java.util.*;

@Entity @Table(name="carts",uniqueConstraints=@UniqueConstraint(name="uk_cart_owner",columnNames="owner_id"))
public class Cart {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="owner_id",nullable=false) private Account owner;
    @OneToMany(mappedBy="cart",cascade=CascadeType.ALL,orphanRemoval=true) private List<CartLine> items=new ArrayList<>();
    protected Cart() { }
    public Cart(Account owner){this.owner=owner;}
    public UUID getId(){return id;} public Account getOwner(){return owner;} public List<CartLine> getItems(){return items;}
    public void add(Product product,int quantity){items.stream().filter(i->i.getProduct().getId().equals(product.getId())).findFirst().ifPresentOrElse(i->i.setQuantity(i.getQuantity()+quantity),()->items.add(new CartLine(this,product,quantity)));}
    public void setQuantity(UUID lineId,int quantity){CartLine line=items.stream().filter(i->i.getId().equals(lineId)).findFirst().orElseThrow();if(quantity==0)items.remove(line);else line.setQuantity(quantity);}
    public void remove(UUID lineId){items.removeIf(i->i.getId().equals(lineId));}
    public void clear(){items.clear();}
}
