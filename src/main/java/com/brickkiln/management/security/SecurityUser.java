package com.brickkiln.management.security;

import com.brickkiln.management.auth.entity.Entitlement;
import com.brickkiln.management.auth.entity.Role;
import com.brickkiln.management.auth.entity.UserAccount;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

@Getter
@AllArgsConstructor
public class SecurityUser implements UserDetails {

    private final Long id;
    private final String username;
    private final String password;
    private final boolean enabled;
    private final Collection<? extends GrantedAuthority> authorities;

    public static SecurityUser build(UserAccount userAccount) {
        Set<GrantedAuthority> authorities = new HashSet<>();

        for (Role role : userAccount.getRoles()) {
            if (role.isActive()) {
                // Grant the role name itself so hasRole()/hasAnyRole() checks work
                // (e.g. hasAnyRole('ADMIN') matches authority ROLE_ADMIN).
                authorities.add(new SimpleGrantedAuthority(role.getName()));
                for (Entitlement entitlement : role.getEntitlements()) {
                    authorities.add(new SimpleGrantedAuthority(entitlement.getCode()));
                }
            }
        }

        return new SecurityUser(
                userAccount.getId(),
                userAccount.getUsername(),
                userAccount.getPasswordHash(),
                userAccount.isEnabled(),
                authorities
        );
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
