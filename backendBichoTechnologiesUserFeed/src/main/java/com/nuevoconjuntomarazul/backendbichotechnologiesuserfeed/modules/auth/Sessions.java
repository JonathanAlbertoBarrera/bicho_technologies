package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
class Sessions {
    private static final Duration ACCESS_TTL = Duration.ofMinutes(10);
    private static final Duration SESSION_TTL = Duration.ofDays(7);
    static final String ISSUER = "bicho";
    static final String AUDIENCE = "bicho-api";
    private final SessionRepository rows;
    private final AccountRepository accounts;
    private final ResetRepository resets;
    private final AuthSettings settings;
    private final JwtEncoder encoder;

    Sessions(SessionRepository rows, AccountRepository accounts, ResetRepository resets, AuthSettings settings, JwtEncoder encoder) {
        this.rows = rows;
        this.accounts = accounts;
        this.resets = resets;
        this.settings = settings;
        this.encoder = encoder;
    }

    void start(UUID account, HttpServletResponse response) {
        UUID id = UUID.randomUUID();
        String token = Tokens.create();
        OffsetDateTime expiry = OffsetDateTime.now(ZoneOffset.UTC).plus(SESSION_TTL);
        rows.save(new AuthSession(id, account, Tokens.hash(token), expiry));
        write(id, new Session(account, expiry), token, response);
    }

    @Transactional
    public boolean refresh(HttpServletRequest request, HttpServletResponse response) {
        Refresh current = readRefresh(request).orElse(null);
        if (current == null) return false;
        var session = rows.findById(current.id()).orElse(null);
        if (session == null || accounts.findById(session.accountId).filter(a -> a.enabled).isEmpty()) return false;
        String next = Tokens.create();
        if (rows.rotate(current.id(), Tokens.hash(current.token()), Tokens.hash(next), OffsetDateTime.now()) != 1) return false;
        write(current.id(), new Session(session.accountId, session.expiresAt), next, response);
        return true;
    }

    @Transactional
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        readRefresh(request).ifPresent(current -> rows.revoke(current.id(), Tokens.hash(current.token())));
        cookie(response, "ACCESS", "", Duration.ZERO);
        cookie(response, "REFRESH", "", Duration.ZERO);
    }

    @Transactional(readOnly = true)
    public JwtAuthenticationToken authenticate(Jwt jwt) {
        UUID id;
        UUID subject;
        try {
            id = UUID.fromString(jwt.getClaimAsString("sid"));
            subject = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException invalid) {
            throw new InvalidBearerTokenException("Sesión inválida");
        }
        if (rows.findById(id).filter(s -> s.accountId.equals(subject) && s.expiresAt.isAfter(OffsetDateTime.now())).isEmpty())
            throw new InvalidBearerTokenException("Sesión inválida");
        var account = accounts.findById(subject).filter(a -> a.enabled)
                .orElseThrow(() -> new InvalidBearerTokenException("Sesión inválida"));
        var authorities = new java.util.ArrayList<SimpleGrantedAuthority>();
        account.roleCodes().forEach(role -> authorities.add(new SimpleGrantedAuthority(role)));
        account.permissionCodes().forEach(code -> authorities.add(new SimpleGrantedAuthority("PERM_" + code)));
        return new JwtAuthenticationToken(jwt, authorities);
    }

    String accessToken(HttpServletRequest request) {
        return readCookie(request, "ACCESS");
    }

    @Scheduled(fixedDelay = 3600000)
    @Transactional
    public void purgeExpired() {
        var now = OffsetDateTime.now();
        rows.purge(now);
        resets.purge(now);
    }

    private void write(UUID id, Session session, String refresh, HttpServletResponse response) {
        var now = java.time.Instant.now();
        var expiry = session.expires().toInstant();
        var accessExpiry = now.plus(ACCESS_TTL);
        if (expiry.isBefore(accessExpiry)) accessExpiry = expiry;
        var claims = JwtClaimsSet.builder().issuer(ISSUER).audience(List.of(AUDIENCE))
                .subject(session.account().toString()).claim("sid", id.toString())
                .issuedAt(now).expiresAt(accessExpiry).build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        cookie(response, "ACCESS", token, Duration.between(now, accessExpiry));
        cookie(response, "REFRESH", id + "." + refresh, Duration.between(now, expiry));
    }

    private void cookie(HttpServletResponse response, String name, String value, Duration age) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(settings.cookie(name), value)
                .path(settings.cookiePath()).httpOnly(true).secure(settings.secureCookies()).sameSite("Lax").maxAge(age).build().toString());
    }

    private Optional<Refresh> readRefresh(HttpServletRequest request) {
        String value = readCookie(request, "REFRESH");
        if (value == null || value.length() != 80 || value.charAt(36) != '.') return Optional.empty();
        String token = value.substring(37);
        if (!Tokens.valid(token)) return Optional.empty();
        try {
            return Optional.of(new Refresh(UUID.fromString(value.substring(0, 36)), token));
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }

    private String readCookie(HttpServletRequest request, String name) {
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (settings.cookie(name).equals(cookie.getName())) return cookie.getValue();
            }
        }
        return null;
    }

    private record Session(UUID account, OffsetDateTime expires) {}
    private record Refresh(UUID id, String token) {}
}
