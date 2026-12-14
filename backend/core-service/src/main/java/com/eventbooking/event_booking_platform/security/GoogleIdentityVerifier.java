package com.eventbooking.event_booking_platform.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.MappedJwtClaimSetConverter;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

@Component
public class GoogleIdentityVerifier {
    private static final String GOOGLE_KEYS = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> GOOGLE_ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");
    private final String clientId;
    private final NimbusJwtDecoder decoder;

    public GoogleIdentityVerifier(@Value("${eventline.google.client-id:}") String clientId) {
        this.clientId = clientId.strip();
        this.decoder = this.clientId.isEmpty() ? null : createDecoder(this.clientId);
    }

    private static NimbusJwtDecoder createDecoder(String audience) {
        NimbusJwtDecoder candidate = NimbusJwtDecoder.withJwkSetUri(GOOGLE_KEYS)
                .jwsAlgorithm(SignatureAlgorithm.RS256).build();
        candidate.setClaimSetConverter(MappedJwtClaimSetConverter.withDefaults(Map.of(JwtClaimNames.ISS, source -> source)));
        candidate.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                new JwtClaimValidator<String>(JwtClaimNames.ISS, issuer -> issuer != null && GOOGLE_ISSUERS.contains(issuer)),
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD, aud -> aud != null && aud.contains(audience))));
        return candidate;
    }

    public String clientId() {
        return clientId;
    }

    public GoogleIdentity verify(String credential, String nonce) {
        if (decoder == null || nonce == null) throw rejected();
        try {
            Jwt token = decoder.decode(credential);
            String email = token.getClaimAsString("email");
            String subject = token.getSubject();
            String signedNonce = token.getClaimAsString("nonce");
            if (token.getExpiresAt() == null || subject == null || subject.isBlank() || subject.length() > 255
                    || email == null || email.length() > 255 || !Boolean.TRUE.equals(token.getClaimAsBoolean("email_verified"))
                    || signedNonce == null || !MessageDigest.isEqual(
                            nonce.getBytes(StandardCharsets.UTF_8), signedNonce.getBytes(StandardCharsets.UTF_8))) {
                throw rejected();
            }
            String name = token.getClaimAsString("name");
            return new GoogleIdentity(subject, email.strip().toLowerCase(Locale.ROOT),
                    name == null || name.isBlank() ? email : name.strip());
        } catch (JwtException | IllegalArgumentException ex) {
            throw rejected();
        }
    }

    private static BadCredentialsException rejected() {
        return new BadCredentialsException("Google sign-in could not be verified. Refresh the sign-in page and try again.");
    }

    public record GoogleIdentity(String subject, String email, String name) {}
}
