package com.eventbooking.event_booking_platform;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.eventbooking.event_booking_platform.model.Role;
import com.eventbooking.event_booking_platform.model.User;
import com.eventbooking.event_booking_platform.repository.UserRepository;
import com.eventbooking.event_booking_platform.security.GoogleIdentityVerifier.GoogleIdentity;
import com.eventbooking.event_booking_platform.security.JwtService;
import com.eventbooking.event_booking_platform.service.AuthService;

@ExtendWith(MockitoExtension.class)
class GoogleAccountTest {
    @Mock private UserRepository users;
    @Mock private PasswordEncoder passwords;
    @Mock private JwtService tokens;
    @InjectMocks private AuthService auth;
    private final GoogleIdentity identity = new GoogleIdentity("google-subject", "person@example.com", "Person");

    @Test
    void newGoogleAccountIsAlwaysAnAttendee() {
        when(passwords.encode(anyString())).thenReturn("random-password-hash");
        when(users.saveAndFlush(any(User.class))).thenAnswer(call -> {
            User user = call.getArgument(0);
            user.setId(7L);
            return user;
        });
        auth.loginWithGoogle(identity);
        verify(tokens).generateToken(7L, identity.email(), Role.USER);
    }

    @Test
    void matchingAnExistingEmailDoesNotLinkOrGrantItsRole() {
        when(users.existsByEmailIgnoreCase(identity.email())).thenReturn(true);
        assertThatThrownBy(() -> auth.loginWithGoogle(identity)).isInstanceOf(BadCredentialsException.class);
        verify(users, never()).saveAndFlush(any(User.class));
    }

    @Test
    void returningGoogleAccountUsesTheStoredSubjectIdentity() {
        User existing = new User(4L, "Existing", "original@example.com", "random-password-hash", Role.USER);
        existing.setGoogleSubject(identity.subject());
        when(users.findByGoogleSubject(identity.subject())).thenReturn(Optional.of(existing));
        auth.loginWithGoogle(identity);
        verify(tokens).generateToken(4L, "original@example.com", Role.USER);
        verify(users, never()).saveAndFlush(any(User.class));
    }
}
