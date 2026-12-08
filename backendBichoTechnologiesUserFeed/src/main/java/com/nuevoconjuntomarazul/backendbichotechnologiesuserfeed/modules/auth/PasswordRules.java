package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class PasswordRules {
    static final String SPECIAL = "!@#%*_+=:.?-";
    private static final java.util.regex.Pattern ALLOWED =
            java.util.regex.Pattern.compile("[A-Za-z0-9" + java.util.regex.Pattern.quote(SPECIAL) + "]{8,128}");

    static void require(String password) {
        if (password == null || !ALLOWED.matcher(password).matches()
                || !password.chars().anyMatch(Character::isUpperCase)
                || !password.chars().anyMatch(Character::isLowerCase)
                || !password.chars().anyMatch(c -> SPECIAL.indexOf(c) >= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Usa de 8 a 128 caracteres, mayúscula, minúscula y un símbolo de " + SPECIAL);
        }
    }

    private PasswordRules() {}
}
