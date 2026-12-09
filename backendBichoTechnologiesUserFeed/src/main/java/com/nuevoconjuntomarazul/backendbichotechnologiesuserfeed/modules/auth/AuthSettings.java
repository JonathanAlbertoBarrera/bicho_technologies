package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import java.net.URI;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("bicho.auth")
record AuthSettings(URI publicOrigin, boolean secureCookies, String jwtSecret,
                    boolean googleEnabled, String googleClientId, String googleClientSecret,
                    boolean recoveryEnabled, String mailFrom, String publicPath) {

    AuthSettings {
        publicPath = publicPath == null ? "" : publicPath;
        if (!publicPath.isEmpty() && !publicPath.matches("(/[a-z0-9-]+)+")) {
            throw new IllegalArgumentException("El prefijo público debe contener segmentos de URL válidos.");
        }
        String scheme = publicOrigin.getScheme();
        String host = publicOrigin.getHost();
        boolean local = "localhost".equals(host) || "127.0.0.1".equals(host);
        if (host == null || publicOrigin.getRawUserInfo() != null || publicOrigin.getRawQuery() != null
                || publicOrigin.getRawFragment() != null || !publicOrigin.getRawPath().isEmpty()
                || (secureCookies ? !"https".equals(scheme) : !local || !"http".equals(scheme))) {
            throw new IllegalArgumentException("BICHO_PUBLIC_ORIGIN debe ser un origen HTTPS, o HTTP en loopback para desarrollo");
        }
        if (googleEnabled && (googleClientId.isBlank() || googleClientSecret.isBlank())) {
            throw new IllegalArgumentException("Completa el Client ID y el Client Secret de Google");
        }
    }

    SecretKey signingKey() {
        byte[] key;
        try {
            key = Base64.getDecoder().decode(jwtSecret);
        } catch (IllegalArgumentException ignored) {
            throw new IllegalArgumentException("BICHO_JWT_SECRET debe estar en Base64");
        }
        if (key.length < 32) {
            throw new IllegalArgumentException("BICHO_JWT_SECRET debe contener al menos 32 bytes aleatorios");
        }
        return new SecretKeySpec(key, "HmacSHA256");
    }

    String url(String path) {
        return publicOrigin + publicPath + path;
    }

    String cookiePath() { return publicPath + "/"; }

    String cookie(String name) {
        if (!publicPath.isEmpty()) return (secureCookies ? "__Secure-" : "") + "BICHO" + publicPath.replace('/', '-') + "-" + name;
        return (secureCookies ? "__Host-" : "") + "BICHO-" + name;
    }
}
