package com.eventbooking.event_booking_platform.service;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.eventbooking.event_booking_platform.dto.AuthResponse;
import com.eventbooking.event_booking_platform.dto.LoginRequest;
import com.eventbooking.event_booking_platform.dto.RegisterRequest;
import com.eventbooking.event_booking_platform.model.Role;
import com.eventbooking.event_booking_platform.model.User;
import com.eventbooking.event_booking_platform.repository.UserRepository;
import com.eventbooking.event_booking_platform.security.GoogleIdentityVerifier.GoogleIdentity;
import com.eventbooking.event_booking_platform.security.JwtService;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        if (request.getRole() != null && request.getRole() != Role.USER) {
            throw new IllegalArgumentException("Role " + request.getRole() + " cannot be self-assigned during registration");
        }
        String email = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmailIgnoreCase(email)) throw new IllegalArgumentException("Email already registered");
        User user = new User(null, request.getName().strip(), email, passwordEncoder.encode(request.getPassword()), Role.USER);
        return createSession(userRepository.save(user));
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(request.getEmail()))
                .orElseThrow(AuthService::invalidPassword);
        if (!user.isActive() || user.getGoogleSubject() != null
                || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw invalidPassword();
        }
        return createSession(user);
    }

    public AuthResponse loginWithGoogle(GoogleIdentity identity) {
        Optional<User> existing = userRepository.findByGoogleSubject(identity.subject());
        if (existing.isPresent()) return createGoogleSession(existing.get());
        if (userRepository.existsByEmailIgnoreCase(identity.email())) throw emailInUse();

        String name = identity.name();
        if (name.length() > 120) name = name.substring(0, 120);
        User user = new User(null, name, identity.email(), passwordEncoder.encode(UUID.randomUUID().toString()), Role.USER);
        user.setGoogleSubject(identity.subject());
        try {
            return createGoogleSession(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException ex) {
            // A simultaneous initial sign-in may already have created this Google identity.
            return createGoogleSession(userRepository.findByGoogleSubject(identity.subject()).orElseThrow(AuthService::emailInUse));
        }
    }

    private AuthResponse createGoogleSession(User user) {
        if (!user.isActive()) throw new BadCredentialsException("This account is inactive.");
        return createSession(user);
    }

    private AuthResponse createSession(User user) {
        AuthResponse response = new AuthResponse();
        response.setToken(jwtService.generateToken(user.getId(), user.getEmail(), user.getRole()));
        response.setName(user.getName());
        response.setEmail(user.getEmail());
        return response;
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static BadCredentialsException emailInUse() {
        return new BadCredentialsException("An account with this email already exists. Sign in with its original method.");
    }

    private static BadCredentialsException invalidPassword() {
        return new BadCredentialsException("Invalid email or password");
    }
}
