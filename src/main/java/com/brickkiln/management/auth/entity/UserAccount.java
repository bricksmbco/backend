package com.brickkiln.management.auth.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.brickkiln.management.common.entity.BaseEntity;
import jakarta.persistence.*;
import jakarta.persistence.FetchType;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "user_accounts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserAccount extends BaseEntity {
    private String username;
    @Column(name = "password_hash")
    private String password;
    private String email;
    @Builder.Default
    private boolean enabled = true;
    private LocalDateTime lastLoginAt;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private com.brickkiln.management.employee.entity.Employee employee;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "user_account_roles",
        joinColumns = @JoinColumn(name = "user_account_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    public void addRole(Role role) {
        this.roles.add(role);
    }

    public String getPasswordHash() {
        return password;
    }

    public void setPasswordHash(String hash) {
        this.password = hash;
    }
}