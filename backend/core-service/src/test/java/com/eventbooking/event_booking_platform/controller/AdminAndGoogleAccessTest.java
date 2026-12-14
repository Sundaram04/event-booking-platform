package com.eventbooking.event_booking_platform.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.eventbooking.event_booking_platform.config.SecurityConfig;
import com.eventbooking.event_booking_platform.dto.AdminEventResponse;
import com.eventbooking.event_booking_platform.dto.AuthResponse;
import com.eventbooking.event_booking_platform.security.GoogleIdentityVerifier;
import com.eventbooking.event_booking_platform.security.GoogleIdentityVerifier.GoogleIdentity;
import com.eventbooking.event_booking_platform.security.JwtService;
import com.eventbooking.event_booking_platform.service.AuthService;
import com.eventbooking.event_booking_platform.service.EventService;

@WebMvcTest({AdminEventController.class, GoogleAuthController.class})
@Import(SecurityConfig.class)
class AdminAndGoogleAccessTest {
    @TestConfiguration
    static class MockMvcSecurityConfig {
        @Bean
        MockMvcBuilderCustomizer securityMockMvcCustomizer() {
            return builder -> builder.apply(springSecurity());
        }
    }

    @Autowired private MockMvc mvc;
    @MockitoBean private JwtService jwt;
    @MockitoBean private EventService events;
    @MockitoBean private AuthService auth;
    @MockitoBean private GoogleIdentityVerifier google;

    @Test
    void anonymousRequestsCannotAccessModerationRoutes() throws Exception {
        mvc.perform(get("/api/v1/admin/events")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = {"ORGANIZER", "USER"})
    void nonAdminsCannotChangeListingVisibility() throws Exception {
        mvc.perform(put("/api/v1/admin/events/1/visibility").contentType(MediaType.APPLICATION_JSON)
                .content("{\"published\":false,\"reason\":\"Review required\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@eventline.example", roles = "ADMIN")
    void adminCanReadAndModerateListings() throws Exception {
        AdminEventResponse result = new AdminEventResponse(1L, "Demo concert", "2030-01-01",
                "organizer@eventline.example", false, "Review required", "admin@eventline.example", null);
        when(events.getAdminEvents()).thenReturn(List.of(result));
        when(events.changeVisibility(1L, false, "Review required", "admin@eventline.example")).thenReturn(result);
        mvc.perform(get("/api/v1/admin/events")).andExpect(status().isOk()).andExpect(jsonPath("$[0].published").value(false));
        mvc.perform(put("/api/v1/admin/events/1/visibility").contentType(MediaType.APPLICATION_JSON)
                .content("{\"published\":false,\"reason\":\"Review required\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.moderationReason").value("Review required"));
        verify(events).changeVisibility(1L, false, "Review required", "admin@eventline.example");
    }

    @Test
    void googleChallengeIsBoundToTheSessionAndCanOnlyBeUsedOnce() throws Exception {
        when(google.clientId()).thenReturn("test.apps.googleusercontent.com");
        GoogleIdentity identity = new GoogleIdentity("provider-subject", "attendee@example.com", "Attendee");
        when(google.verify(eq("mock-credential"), anyString())).thenReturn(identity);
        AuthResponse session = new AuthResponse();
        session.setToken("eventline-session");
        when(auth.loginWithGoogle(identity)).thenReturn(session);

        MockHttpSession browser = (MockHttpSession) mvc.perform(get("/api/v1/auth/google"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nonce").isString())
                .andReturn().getRequest().getSession(false);
        String body = "{\"credential\":\"mock-credential\"}";
        mvc.perform(post("/api/v1/auth/google").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/google").session(browser).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").value("eventline-session"));
        mvc.perform(post("/api/v1/auth/google").session(browser).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
    }
}
