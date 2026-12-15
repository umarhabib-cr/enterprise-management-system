package com.umarhabib.ems.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(UserAccountRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users; this.passwordEncoder = passwordEncoder; this.jwtService = jwtService;
    }
    public record Credentials(@NotBlank @Email @Size(max=255) String email,
                               @NotBlank @Size(min=10, max=72) String password) {}
    public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds, String email, String role) {}

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody Credentials request) {
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw new IllegalArgumentException("An account with this email already exists.");
        UserAccount user = users.save(new UserAccount(email, passwordEncoder.encode(request.password())));
        return response(user);
    }
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody Credentials request) {
        UserAccount user = users.findByEmailIgnoreCase(request.email().trim())
            .filter(UserAccount::isEnabled)
            .filter(account -> passwordEncoder.matches(request.password(), account.getPasswordHash()))
            .orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException("Invalid email or password."));
        return response(user);
    }
    private AuthResponse response(UserAccount user) {
        return new AuthResponse(jwtService.generate(user), "Bearer", 3600, user.getEmail(), user.getRole().name());
    }
}
