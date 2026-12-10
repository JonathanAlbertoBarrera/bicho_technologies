package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import java.time.Duration;
import javax.crypto.SecretKey;
import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.common.ApiResponse;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AuthSettings.class)
@EnableScheduling
class SecurityConfig {
    @Bean
    PasswordEncoder passwords() {
        return new Argon2PasswordEncoder(16, 32, 1, 19 * 1024, 2);
    }

    @Bean
    SecretKey jwtKey(AuthSettings settings) {
        return settings.signingKey();
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey key) {
        return NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey key) {
        var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtIssuerValidator(Sessions.ISSUER),
                new JwtTimestampValidator(Duration.ofSeconds(10)),
                new JwtClaimValidator<java.util.List<String>>("aud", values -> values != null && values.contains(Sessions.AUDIENCE)),
                new JwtClaimValidator<java.time.Instant>("exp", java.util.Objects::nonNull)));
        return decoder;
    }

    @Bean
    @Order(1)
    SecurityFilterChain api(HttpSecurity http, Sessions sessions, AuthSettings settings) {
        protectCsrf(http, settings);
        http.securityMatcher("/api/users/**", "/api/admin/**", "/api/empresas", "/api/empresas/**", "/api/catalogo", "/api/catalogo/**", "/api/catalogos-sistema/**", "/api/estudios", "/api/estudios/**")
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/estudios/empresas", "/api/estudios/sucursales", "/api/estudios/tipos").hasAuthority("PERM_ESTUDIO_GESTIONAR")
                        .requestMatchers(HttpMethod.GET, "/api/estudios/{id}/resultados").hasAnyAuthority("PERM_ESTUDIO_GESTIONAR", "PERM_ESTUDIO_RESULTADOS_EMPRESA")
                        .requestMatchers(HttpMethod.GET, "/api/estudios", "/api/estudios/{id}").hasAnyAuthority("PERM_ESTUDIO_GESTIONAR", "PERM_ESTUDIO_RESULTADOS_EMPRESA", "PERM_ESTUDIO_RESPONDER")
                        .requestMatchers(HttpMethod.POST, "/api/estudios", "/api/estudios/productos").hasAuthority("PERM_ESTUDIO_GESTIONAR")
                        .requestMatchers(HttpMethod.PATCH, "/api/estudios/{id}/estado").hasAuthority("PERM_ESTUDIO_GESTIONAR")
                        .requestMatchers(HttpMethod.POST, "/api/estudios/{id}/respuestas").hasAuthority("PERM_ESTUDIO_RESPONDER")
                        .requestMatchers(HttpMethod.GET, "/api/catalogo/alcance").hasAnyAuthority("PERM_CATALOGO_GESTIONAR", "PERM_CATALOGO_EMPRESA", "PERM_ESTUDIO_RESULTADOS_EMPRESA")
                        .requestMatchers("/api/catalogo", "/api/catalogo/**").hasAnyAuthority("PERM_CATALOGO_GESTIONAR", "PERM_CATALOGO_EMPRESA")
                        .requestMatchers(HttpMethod.GET, "/api/catalogos-sistema/{grupo}").hasAuthority("PERM_CATALOGOS_SISTEMA_LISTAR")
                        .requestMatchers(HttpMethod.POST, "/api/catalogos-sistema/{grupo}").hasAuthority("PERM_CATALOGOS_SISTEMA_CREAR")
                        .requestMatchers(HttpMethod.PUT, "/api/catalogos-sistema/{grupo}/{id}").hasAuthority("PERM_CATALOGOS_SISTEMA_EDITAR")
                        .requestMatchers(HttpMethod.PATCH, "/api/catalogos-sistema/{grupo}/{id}/estado").hasAuthority("PERM_CATALOGOS_SISTEMA_CAMBIAR_ESTATUS")
                        .requestMatchers(HttpMethod.GET, "/api/empresas/tipos-establecimiento").hasAnyAuthority("PERM_EMPRESA_CREAR", "PERM_EMPRESA_EDITAR")
                        .requestMatchers("/api/admin/**").hasAuthority("PERM_" + Accounts.MANAGE)
                        .requestMatchers(HttpMethod.GET, "/api/users/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/empresas").hasAuthority("PERM_EMPRESA_LISTAR")
                         .requestMatchers(HttpMethod.GET, "/api/empresas/{id}/sucursales").hasAnyAuthority("PERM_EMPRESA_LISTAR", "PERM_EMPRESA_CONSULTAR")
                        .requestMatchers(HttpMethod.POST, "/api/empresas/{id}/sucursales").hasAuthority("PERM_EMPRESA_EDITAR")
                        .requestMatchers(HttpMethod.PUT, "/api/empresas/{id}/sucursales/{sucursalId}").hasAuthority("PERM_EMPRESA_EDITAR")
                        .requestMatchers(HttpMethod.PATCH, "/api/empresas/{id}/sucursales/{sucursalId}/estado").hasAuthority("PERM_EMPRESA_CAMBIAR_ESTATUS")
                        .requestMatchers(HttpMethod.GET, "/api/empresas/{id}").hasAuthority("PERM_EMPRESA_CONSULTAR")
                        .requestMatchers(HttpMethod.POST, "/api/empresas", "/api/empresas/alta").hasAuthority("PERM_EMPRESA_CREAR")
                        .requestMatchers(HttpMethod.PUT, "/api/empresas/{id}").hasAuthority("PERM_EMPRESA_EDITAR")
                        .requestMatchers(HttpMethod.PATCH, "/api/empresas/{id}/estatus").hasAuthority("PERM_EMPRESA_CAMBIAR_ESTATUS")
                        .anyRequest().denyAll())
                .requestCache(cache -> cache.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req, res, e) -> failure(res, HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler((req, res, e) -> failure(res, HttpStatus.FORBIDDEN)))
                .oauth2ResourceServer(oauth -> oauth.bearerTokenResolver(sessions::accessToken)
                        .authenticationEntryPoint((req, res, e) -> failure(res, HttpStatus.UNAUTHORIZED))
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(sessions::authenticate)));
        return http.build();
    }

    @Bean
    SecurityFilterChain auth(HttpSecurity http, AuthSettings settings, Accounts accounts) {
        protectCsrf(http, settings);
        http.securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()))
                .exceptionHandling(errors -> errors.accessDeniedHandler((req, res, e) -> failure(res, HttpStatus.FORBIDDEN)))
                .requestCache(cache -> cache.disable())
                .logout(logout -> logout.disable())
                .authorizeHttpRequests(auth -> {
                    auth.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                            .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                            .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login",
                                    "/api/auth/refresh", "/api/auth/logout", "/api/auth/recovery", "/api/auth/reset").permitAll();
                    if (settings.googleEnabled()) {
                        auth.requestMatchers(HttpMethod.GET, "/oauth2/authorization/google", "/login/oauth2/code/google").permitAll();
                    }
                    auth.anyRequest().denyAll();
                });
        if (settings.googleEnabled()) {
            ClientRegistrationRepository registrations = new InMemoryClientRegistrationRepository(
                    CommonOAuth2Provider.GOOGLE.getBuilder("google").scope("openid", "email")
                            .clientId(settings.googleClientId()).clientSecret(settings.googleClientSecret())
                            .redirectUri(settings.url("/login/oauth2/code/google")).build());
            var resolver = new DefaultOAuth2AuthorizationRequestResolver(registrations, "/oauth2/authorization");
            resolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
            http.oauth2Login(oauth -> oauth.clientRegistrationRepository(registrations)
                    .authorizedClientRepository(new HttpSessionOAuth2AuthorizedClientRepository())
                    .authorizationEndpoint(endpoint -> endpoint.authorizationRequestResolver(resolver))
                    .successHandler((request, response, authentication) -> {
                        boolean signedIn = authentication.getPrincipal() instanceof OidcUser user && accounts.google(user, response);
                        finishGoogle(request, response, settings, signedIn);
                    })
                    .failureHandler((request, response, failure) -> finishGoogle(request, response, settings, false)));
        }
        return http.build();
    }

    private void protectCsrf(HttpSecurity http, AuthSettings settings) {
        var csrf = new CookieCsrfTokenRepository();
        csrf.setCookieName(settings.cookie("CSRF"));
        csrf.setCookieCustomizer(c -> c.path(settings.cookiePath()).httpOnly(true).secure(settings.secureCookies()).sameSite("Lax"));
        http.csrf(config -> config.csrfTokenRepository(csrf)
                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()));
    }

    private void failure(HttpServletResponse response, HttpStatus status) throws java.io.IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        new tools.jackson.databind.ObjectMapper().writeValue(response.getOutputStream(),
                ApiResponse.failure(status, status.getReasonPhrase()));
    }

    private void finishGoogle(HttpServletRequest request, HttpServletResponse response, AuthSettings settings, boolean signedIn)
            throws java.io.IOException {
        var session = request.getSession(false);
        if (session != null) session.invalidate();
        response.sendRedirect(settings.url(signedIn ? "/acceso" : "/acceso?google=error"));
    }
}
