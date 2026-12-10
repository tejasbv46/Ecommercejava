package com.ecommerce.shop.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity @Table(name="addresses",indexes=@Index(name="idx_address_owner",columnList="owner_id"))
public class Address {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="owner_id",nullable=false) private Account owner;
    @Column(nullable=false,length=100) private String recipient;
    @Column(nullable=false,length=180) private String line1;
    @Column(length=180) private String line2;
    @Column(nullable=false,length=100) private String city;
    @Column(nullable=false,length=100) private String state;
    @Column(nullable=false,length=20) private String postalCode;
    @Column(nullable=false,length=80) private String country;
    protected Address() { }
    public Address(Account owner,String recipient,String line1,String line2,String city,String state,String postalCode,String country){this.owner=owner;this.recipient=recipient;this.line1=line1;this.line2=line2;this.city=city;this.state=state;this.postalCode=postalCode;this.country=country;}
    public UUID getId(){return id;} public Account getOwner(){return owner;} public String getRecipient(){return recipient;} public String getLine1(){return line1;} public String getLine2(){return line2;} public String getCity(){return city;} public String getState(){return state;} public String getPostalCode(){return postalCode;} public String getCountry(){return country;} public String snapshot(){return recipient+"\n"+line1+(line2==null||line2.isBlank()?"":"\n"+line2)+"\n"+city+", "+state+" "+postalCode+"\n"+country;}
}
