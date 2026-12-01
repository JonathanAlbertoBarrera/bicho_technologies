package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class Accounts {
    static final String ADMIN = "USER_ADMINISTRADORJ";
    static final String DEFAULT_ROLE = "USER_ENCUESTADO";
    static final String MANAGE = "GESTIONAR_IDENTIDAD";
    private final AccountRepository accounts;
    private final RoleRepository roles;
    private final ResetRepository resets;
    private final SessionRepository sessionRows;
    private final PasswordEncoder passwords;
    private final Sessions sessions;
    private final AuthLimits limits;
    private final String dummy;

    Accounts(AccountRepository accounts, RoleRepository roles, ResetRepository resets,
             SessionRepository sessionRows, PasswordEncoder passwords, Sessions sessions, AuthLimits limits) {
        this.accounts = accounts;
        this.roles = roles;
        this.resets = resets;
        this.sessionRows = sessionRows;
        this.passwords = passwords;
        this.sessions = sessions;
        this.limits = limits;
        dummy = passwords.encode(Tokens.create());
    }

    static String normalize(String email) { return email.strip().toLowerCase(Locale.ROOT); }

    void register(String email, String password) {
        PasswordRules.require(password);
        String hash = limits.passwordWork(() -> passwords.encode(password));
        try {
            accounts.saveAndFlush(new Account(email, hash, null, roles.findById(DEFAULT_ROLE).orElseThrow()));
        } catch (DataIntegrityViolationException conflict) {
            if (!accounts.existsByEmail(email)) throw conflict;
        }
    }

    @Transactional
    public boolean login(String email, String password, HttpServletResponse response) {
        Account user = accounts.lockByEmail(email).orElse(null);
        String hash = user == null || !user.enabled || user.passwordHash == null ? dummy : user.passwordHash;
        if (!limits.passwordWork(() -> passwords.matches(password, hash)) || user == null
                || user.passwordHash == null || !user.enabled) return false;
        sessions.start(user.id, response);
        return true;
    }

    public boolean google(OidcUser user, HttpServletResponse response) {
        var identity = user.getIdToken();
        String email = identity.getEmail();
        String subject = identity.getSubject();
        if (!Boolean.TRUE.equals(identity.getEmailVerified()) || email == null || subject == null
                || email.length() > 254 || subject.length() > 255) return false;
        var account = accounts.findByGoogleSubject(subject);
        if (account.isEmpty()) {
            try {
                account = Optional.of(accounts.saveAndFlush(new Account(normalize(email), null, subject,
                        roles.findById(DEFAULT_ROLE).orElseThrow())));
            } catch (DataIntegrityViolationException conflict) {
                account = accounts.findByGoogleSubject(subject);
                if (account.isEmpty() && !accounts.existsByEmail(normalize(email))) throw conflict;
            }
        }
        account.filter(a -> a.enabled).ifPresent(a -> sessions.start(a.id, response));
        return account.filter(a -> a.enabled).isPresent();
    }

    @Transactional(readOnly = true)
    public Optional<Profile> profile(UUID id) {
        return accounts.findById(id).filter(a -> a.enabled).map(Accounts::profileOf);
    }

    static Profile profileOf(Account account) {
        return new Profile(account.id, account.email, account.role.code(), account.enabled,
                account.role.grants().stream().map(Permission::code).sorted().toList());
    }

    @Transactional
    public boolean issueReset(String email, String hash) {
        var account = accounts.lockByEmail(email).filter(a -> a.enabled && a.passwordHash != null);
        account.ifPresent(a -> resets.save(new PasswordReset(a.id, hash, OffsetDateTime.now().plusMinutes(20))));
        return account.isPresent();
    }

    @Transactional
    public boolean reset(String token, String password) {
        PasswordRules.require(password);
        String hash = Tokens.hash(token);
        var candidate = resets.findByTokenHash(hash).orElse(null);
        if (candidate == null) return false;
        var account = accounts.lockById(candidate.accountId).orElse(null);
        if (account == null || !account.enabled || account.passwordHash == null) return false;
        // Reload after acquiring the account lock so another reset cannot consume the same token.
        if (resets.consume(candidate.accountId, hash, OffsetDateTime.now()) != 1) return false;
        account.passwordHash = limits.passwordWork(() -> passwords.encode(password));
        sessionRows.revokeAll(account.id);
        return true;
    }

    record Profile(UUID id, String email, String role, boolean enabled, java.util.List<String> permissions) {}
}
