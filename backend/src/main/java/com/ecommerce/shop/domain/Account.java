package com.ecommerce.shop.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import java.util.UUID;

@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email"))
public class Account {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable = false, length = 120) private String name;
    @Column(nullable = false, length = 190) private String email;
    @Column(nullable = false) private String passwordHash;
    @ManyToMany(fetch=FetchType.EAGER) @JoinTable(name="user_roles",joinColumns=@JoinColumn(name="user_id"),inverseJoinColumns=@JoinColumn(name="role_id")) private Set<Role> roles=new HashSet<>();
    @Column(nullable = false) private Instant createdAt = Instant.now();
    protected Account() { }
    public Account(String name, String email, String passwordHash, Role role) { this.name=name; this.email=email; this.passwordHash=passwordHash; this.roles.add(role); }
    public UUID getId(){return id;} public String getName(){return name;} public String getEmail(){return email;} public String getPasswordHash(){return passwordHash;} public Set<Role> getRoles(){return Collections.unmodifiableSet(roles);} public RoleName primaryRole(){return roles.stream().map(Role::getName).findFirst().orElse(RoleName.CUSTOMER);} public Instant getCreatedAt(){return createdAt;}
}
