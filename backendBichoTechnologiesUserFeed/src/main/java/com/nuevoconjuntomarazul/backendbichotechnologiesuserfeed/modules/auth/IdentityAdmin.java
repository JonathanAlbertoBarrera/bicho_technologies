package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
class IdentityAdmin {
    private static final Set<String> BUILT_INS = Set.of(Accounts.ADMIN, Accounts.DEFAULT_ROLE,
            "USER_EMPRESA", "USER_DATOS_EMPLEADO");
    private final AccountRepository accounts;
    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final SessionRepository sessions;
    private final PasswordEncoder passwords;
    private final AuthLimits limits;

    IdentityAdmin(AccountRepository accounts, RoleRepository roles, PermissionRepository permissions,
                  SessionRepository sessions, PasswordEncoder passwords, AuthLimits limits) {
        this.accounts = accounts;
        this.roles = roles;
        this.permissions = permissions;
        this.sessions = sessions;
        this.passwords = passwords;
        this.limits = limits;
    }

    @Transactional(readOnly = true)
    public List<Accounts.Profile> users(int page) {
        return searchUsers(page, "").items();
    }

    @Transactional(readOnly = true)
    public UserPage searchUsers(int page, String email) {
        var results = accounts.findByEmailContainingIgnoreCase(email.strip(),
                PageRequest.of(Math.max(0, page), 50, Sort.by("email")));
        return new UserPage(results.stream().map(Accounts::profileOf).toList(), results.getNumber(), results.hasNext(), results.getTotalPages());
    }

    record UserPage(List<Accounts.Profile> items, int page, boolean hasNext, int totalPages) {}

    public Accounts.Profile createUser(String email, String password, Set<String> roleCodes) {
        PasswordRules.require(password);
        var assigned = resolveRoles(roleCodes);
        var hash = limits.passwordWork(() -> passwords.encode(password));
        var account = new Account(Accounts.normalize(email), hash, null, assigned.getFirst());
        account.roles.addAll(assigned);
        return Accounts.profileOf(accounts.saveAndFlush(account));
    }

    public Accounts.Profile updateUser(UUID id, Set<String> roleCodes, boolean enabled) {
        var account = accounts.lockById(id).orElseThrow(IdentityAdmin::notFound);
        if (account.hasRole(Accounts.ADMIN) && (!enabled || !roleCodes.contains(Accounts.ADMIN)))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Las cuentas administrativas quedan protegidas.");
        var assigned = resolveRoles(roleCodes);
        account.roles.clear();
        account.roles.addAll(assigned);
        account.enabled = enabled;
        if (!enabled) sessions.revokeAll(id);
        return Accounts.profileOf(account);
    }

    @Transactional(readOnly = true)
    public List<RoleView> listRoles() {
        return roles.findAll().stream().map(this::view).sorted(java.util.Comparator.comparing(RoleView::name)).toList();
    }

    @Transactional(readOnly = true)
    public List<String> listPermissions() {
        return permissions.findAll().stream().map(Permission::code).sorted().toList();
    }

    public RoleView createRole(String code) {
        if (roles.existsById(code)) throw new ResponseStatusException(HttpStatus.CONFLICT, "El rol ya existe.");
        return view(roles.save(new Role(code)));
    }

    public RoleView updateRole(String code, Set<String> grants) {
        if (Accounts.ADMIN.equals(code) || grants.contains(Accounts.MANAGE))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El permiso de gestión pertenece al rol administrador.");
        var role = role(code);
        var selected = permissions.findAllById(grants);
        if (selected.size() != grants.size()) throw notFound();
        role.grants().clear();
        role.grants().addAll(new LinkedHashSet<>(selected));
        return view(role);
    }

    public String createPermission(String code) {
        if (permissions.existsById(code)) throw new ResponseStatusException(HttpStatus.CONFLICT, "El permiso ya existe.");
        return permissions.save(new Permission(code)).code();
    }

    private List<Role> resolveRoles(Set<String> codes) {
        var assigned = roles.findAllById(codes);
        if (assigned.size() != codes.size()) throw notFound();
        return assigned;
    }

    private Role role(String code) { return roles.findById(code).orElseThrow(IdentityAdmin::notFound); }
    private RoleView view(Role role) {
        return new RoleView(role.code(), role.grants().stream().map(Permission::code).sorted().toList(), BUILT_INS.contains(role.code()));
    }
    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el registro.");
    }
    record RoleView(String name, List<String> permissions, boolean builtIn) {}
}
