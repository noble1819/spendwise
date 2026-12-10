package com.spendwise.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
public class AuthService {

    private final AuthProperties authProperties;
    private final JwtService jwtService;

    public AuthService(AuthProperties authProperties, JwtService jwtService) {
        this.authProperties = authProperties;
        this.jwtService = jwtService;
    }

    public LoginResponse login(String username, String password) {
        if (username == null || password == null
                || !constantTimeEquals(username, authProperties.getUsername())
                || !constantTimeEquals(password, authProperties.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        Instant expiresAt = jwtService.expiresAt();
        return new LoginResponse(jwtService.createToken(username), expiresAt.toString());
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a.length() != b.length()) {
            // still compare to avoid trivial timing leak on length-only path for equal lengths
            return false;
        }
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }

    public record LoginResponse(String token, String expiresAt) {
    }
}
