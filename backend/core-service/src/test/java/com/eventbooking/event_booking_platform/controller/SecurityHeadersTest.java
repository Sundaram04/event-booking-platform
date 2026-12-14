package com.eventbooking.event_booking_platform.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.eventbooking.event_booking_platform.EventResponse;
import com.eventbooking.event_booking_platform.config.SecurityConfig;
import com.eventbooking.event_booking_platform.security.JwtService;
import com.eventbooking.event_booking_platform.service.EventService;

@WebMvcTest(EventController.class)
@Import(SecurityConfig.class)
class SecurityHeadersTest {

	@TestConfiguration
	static class MockMvcSecurityConfig {

		@Bean
		MockMvcBuilderCustomizer securityMockMvcCustomizer() {
			return builder -> builder.apply(springSecurity());
		}
	}

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private EventService eventService;

	@MockitoBean
	private JwtService jwtService;

	@Test
	@WithMockUser(roles = "USER")
	void responses_shouldCarryContentSecurityPolicyAndExistingHeaders() throws Exception {
		when(eventService.getEventById(1L)).thenReturn(new EventResponse());

		mockMvc.perform(get("/api/v1/events/1"))
				.andExpect(status().isOk())
				.andExpect(header().string("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'"))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(header().string("X-Frame-Options", "DENY"));
	}
}
