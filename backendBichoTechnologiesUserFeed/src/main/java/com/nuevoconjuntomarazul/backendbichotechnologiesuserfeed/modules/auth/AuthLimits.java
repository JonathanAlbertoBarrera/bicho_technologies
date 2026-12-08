package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
final class AuthLimits {
    private final Map<String, Integer> attempts = new HashMap<>();
    private final Semaphore passwordSlots = new Semaphore(4);
    private long window = -1;

    synchronized void check(String action, String address, String identity, int perAddress, int perIdentity) {
        long current = System.currentTimeMillis() / 600_000;
        if (window != current) {
            attempts.clear();
            window = current;
        }
        if (attempts.size() >= 4096) {
            throw limited();
        }
        boolean allowed = hit(action + ":ip:" + address, perAddress);
        if (!allowed || (identity != null && !hit(action + ":id:" + identity, perIdentity))) {
            throw limited();
        }
    }

    <T> T passwordWork(Supplier<T> work) {
        if (!passwordSlots.tryAcquire()) {
            throw limited();
        }
        try {
            return work.get();
        } finally {
            passwordSlots.release();
        }
    }

    private boolean hit(String key, int limit) {
        int count = attempts.getOrDefault(key, 0);
        if (count >= limit) return false;
        attempts.put(key, count + 1);
        return true;
    }

    private ResponseStatusException limited() {
        return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
    }
}
