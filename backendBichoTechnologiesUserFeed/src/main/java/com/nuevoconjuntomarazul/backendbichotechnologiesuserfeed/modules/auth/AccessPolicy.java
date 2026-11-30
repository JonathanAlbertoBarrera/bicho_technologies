package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import java.util.UUID;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
class AccessPolicy {
    boolean canReadAccount(JwtAuthenticationToken principal, UUID resourceOwner) {
        boolean admin = principal.getAuthorities().stream().anyMatch(role -> role.getAuthority().equals(Accounts.ADMIN));
        return admin || resourceOwner.toString().equals(principal.getToken().getSubject());
    }
}
