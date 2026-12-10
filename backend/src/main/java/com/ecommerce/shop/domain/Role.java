package com.ecommerce.shop.domain;
import jakarta.persistence.*;
import java.util.UUID;
@Entity @Table(name="roles",uniqueConstraints=@UniqueConstraint(name="uk_role_name",columnNames="name"))
public class Role {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private RoleName name;
    protected Role() { }
    public Role(RoleName name){this.name=name;}
    public UUID getId(){return id;} public RoleName getName(){return name;}
}
