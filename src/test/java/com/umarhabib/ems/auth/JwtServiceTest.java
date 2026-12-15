package com.umarhabib.ems.auth;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private static final String SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @Test
    void generatesAndValidatesSignedToken() {
        JwtService service = new JwtService(SECRET, 60_000);
        UserAccount user = new UserAccount("person@example.com", "hashed-password");
        String token = service.generate(user);

        assertTrue(service.isValid(token));
        assertEquals("person@example.com", service.extractSubject(token));
    }

    @Test
    void rejectsMalformedToken() {
        JwtService service = new JwtService(SECRET, 60_000);
        assertFalse(service.isValid("not-a-jwt"));
    }

    @Test
    void rejectsWeakSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtService("short", 60_000));
    }
}
