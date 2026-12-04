package com.school.management.security;

import com.school.management.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * Adapts our JPA {@link User} to Spring Security's {@link UserDetails}.
 * The BCrypt password hash is used only for verification and is never
 * serialized in any API response. Role maps to a ROLE_<name> authority.
 */
public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String username;
    private final String password;
    private final String email;
    private final String roleName;
    private final boolean active;
    private final LocalDateTime createdAt;
    private final Collection<GrantedAuthority> authorities;

    private UserPrincipal(Long id, String username, String password, String email,
                          String roleName, boolean active, LocalDateTime createdAt,
                          Collection<GrantedAuthority> authorities) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.email = email;
        this.roleName = roleName;
        this.active = active;
        this.createdAt = createdAt;
        this.authorities = authorities;
    }

    public static UserPrincipal from(User user) {
        String roleName = user.getRole() != null ? user.getRole().getRoleName() : null;
        List<GrantedAuthority> authorities = roleName == null
                ? List.of()
                : List.of(new SimpleGrantedAuthority("ROLE_" + roleName));
        return new UserPrincipal(
                user.getId(),
                user.getUsername(),
                user.getPasswordHash(),
                user.getEmail(),
                roleName,
                Boolean.TRUE.equals(user.getActive()),
                user.getCreatedAt(),
                authorities
        );
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getRoleName() {
        return roleName;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public Collection<GrantedAuthority> getAuthorities() {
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
        return active;
    }
}
