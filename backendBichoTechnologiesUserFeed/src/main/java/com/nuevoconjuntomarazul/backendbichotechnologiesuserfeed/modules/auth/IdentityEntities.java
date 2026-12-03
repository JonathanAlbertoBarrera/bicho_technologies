package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity @Table(name = "app_account")
class Account {
    @Id UUID id;
    @Column(nullable = false, unique = true, length = 254) String email;
    @Column(name = "password_hash") String passwordHash;
    @Column(name = "google_subject") String googleSubject;
    @ManyToMany
    @JoinTable(name = "app_account_role", joinColumns = @JoinColumn(name = "account_id"),
            inverseJoinColumns = @JoinColumn(name = "role_name"))
    Set<Role> roles = new LinkedHashSet<>();
    boolean enabled = true;
    protected Account() {}
    boolean hasRole(String code) { return roles.stream().anyMatch(role -> role.code().equals(code)); }
    java.util.List<String> roleCodes() { return roles.stream().map(Role::code).sorted().toList(); }
    java.util.List<String> permissionCodes() {
        return roles.stream().flatMap(role -> role.grants().stream()).map(Permission::code).distinct().sorted().toList();
    }
    Account(String email, String passwordHash, String googleSubject, Role role) {
        this.id = UUID.randomUUID();
        this.email = email;
        this.passwordHash = passwordHash;
        this.googleSubject = googleSubject;
        this.roles.add(role);
    }
}

@Entity @Table(name = "app_role")
class Role {
    @Id String name;
    @ManyToMany
    @JoinTable(name = "app_role_permission", joinColumns = @JoinColumn(name = "role_name"),
            inverseJoinColumns = @JoinColumn(name = "permission_name"))
    Set<Permission> permissions = new LinkedHashSet<>();
    protected Role() {}
    Role(String name) { this.name = name; }
    String code() { return name; }
    Set<Permission> grants() { return permissions; }
}

@Entity @Table(name = "app_permission")
class Permission {
    @Id String name;
    protected Permission() {}
    Permission(String name) { this.name = name; }
    String code() { return name; }
}

@Entity @Table(name = "auth_session")
class AuthSession {
    @Id UUID id;
    @Column(name = "account_id") UUID accountId;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "refresh_hash", length = 64) String refreshHash;
    @Column(name = "expires_at") OffsetDateTime expiresAt;
    protected AuthSession() {}
    AuthSession(UUID id, UUID accountId, String refreshHash, OffsetDateTime expiresAt) {
        this.id = id;
        this.accountId = accountId;
        this.refreshHash = refreshHash;
        this.expiresAt = expiresAt;
    }
}

@Entity @Table(name = "auth_password_reset")
class PasswordReset {
    @Id @Column(name = "account_id") UUID accountId;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "token_hash", length = 64) String tokenHash;
    @Column(name = "expires_at") OffsetDateTime expiresAt;
    protected PasswordReset() {}
    PasswordReset(UUID accountId, String tokenHash, OffsetDateTime expiresAt) {
        this.accountId = accountId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }
}
