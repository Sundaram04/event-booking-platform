package com.eventbooking.event_booking_platform.controller;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.eventbooking.event_booking_platform.dto.AuthResponse;
import com.eventbooking.event_booking_platform.security.GoogleIdentityVerifier;
import com.eventbooking.event_booking_platform.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1/auth/google")
public class GoogleAuthController {
    private static final String CHALLENGE = GoogleAuthController.class.getName() + ".challenge";
    private final AuthService auth;
    private final GoogleIdentityVerifier google;

    public GoogleAuthController(AuthService auth, GoogleIdentityVerifier google) {
        this.auth = auth;
        this.google = google;
    }

    @GetMapping
    public ResponseEntity<Map<String, String>> config(HttpServletRequest request) {
        if (google.clientId().isEmpty()) return ResponseEntity.notFound().build();
        String nonce = UUID.randomUUID().toString();
        request.getSession().setAttribute(CHALLENGE, new Challenge(nonce, Instant.now().plus(10, ChronoUnit.MINUTES)));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("clientId", google.clientId(), "nonce", nonce));
    }

    @PostMapping
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody GoogleCredential body, HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) throw missingChallenge();
        Challenge challenge;
        synchronized (session) {
            challenge = (Challenge) session.getAttribute(CHALLENGE);
            session.removeAttribute(CHALLENGE);
        }
        if (challenge == null || !Instant.now().isBefore(challenge.expiresAt())) throw missingChallenge();
        AuthResponse response = auth.loginWithGoogle(google.verify(body.credential(), challenge.nonce()));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(response);
    }

    private static BadCredentialsException missingChallenge() {
        return new BadCredentialsException("Your Google sign-in session expired. Refresh the sign-in page and try again.");
    }

    public record GoogleCredential(@NotBlank @Size(max = 10000) String credential) {}
    private record Challenge(String nonce, Instant expiresAt) {}
}
