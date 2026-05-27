package com.quesscorp.inventory;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final AuthProperties authProperties;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, Instant> tokens = new ConcurrentHashMap<>();

    public AuthService(AuthProperties authProperties) {
        this.authProperties = authProperties;
    }

    public Optional<String> login(String username, String password) {
        if (!authProperties.username().equals(username) || !authProperties.password().equals(password)) {
            return Optional.empty();
        }

        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.put(token, Instant.now());
        return Optional.of(token);
    }

    public boolean isValidToken(String token) {
        return token != null && tokens.containsKey(token);
    }
}
