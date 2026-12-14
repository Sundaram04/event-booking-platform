package com.eventbooking.event_booking_platform.controller;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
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

import com.eventbooking.event_booking_platform.config.SecurityConfig;
import com.eventbooking.event_booking_platform.model.Events;
import com.eventbooking.event_booking_platform.repository.BookingRepository;
import com.eventbooking.event_booking_platform.repository.EventRepository;
import com.eventbooking.event_booking_platform.security.JwtService;
import com.eventbooking.event_booking_platform.service.EventService;

/**
 * Exercises DELETE /api/v1/events/{id} through the real security filter chain,
 * controller, EventService and GlobalExceptionHandler. Only the repositories
 * and JwtService are mocked.
 */
@WebMvcTest(EventController.class)
@Import({ SecurityConfig.class, EventService.class })
class EventDeleteAuthorizationTest {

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
	private EventRepository eventRepository;

	@MockitoBean
	private BookingRepository bookingRepository;

	@MockitoBean
	private JwtService jwtService;

	@BeforeEach
	void setUp() {
		Events eventOwnedByB = new Events();
		eventOwnedByB.setId(10L);
		eventOwnedByB.setTitle("B's event");
		eventOwnedByB.setOrganizerEmail("organizer-b@test.com");
		when(eventRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(eventOwnedByB));
		when(eventRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());
	}

	@Test
	@WithMockUser(username = "organizer-b@test.com", roles = "ORGANIZER")
	void deleteEvent_shouldReturn204_whenOrganizerOwnsTheEvent() throws Exception {
		mockMvc.perform(delete("/api/v1/events/10")).andExpect(status().isNoContent());

		verify(eventRepository).deleteById(10L);
		verify(bookingRepository).existsByEventId(10L);
	}

	@Test
	@WithMockUser(username = "organizer-a@test.com", roles = "ORGANIZER")
	void deleteEvent_shouldReturn403AndNotDelete_whenOrganizerDoesNotOwnTheEvent() throws Exception {
		mockMvc.perform(delete("/api/v1/events/10"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.error").value("Forbidden"))
				// internal exception text must not be exposed
				.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("delete your event"))));

		verify(eventRepository, never()).deleteById(10L);
		verify(bookingRepository, never()).existsByEventId(10L);
	}

	@Test
	@WithMockUser(username = "admin@test.com", roles = "ADMIN")
	void deleteEvent_shouldReturn204_whenCallerIsAdminEvenIfNotOwner() throws Exception {
		mockMvc.perform(delete("/api/v1/events/10")).andExpect(status().isNoContent());

		verify(eventRepository).deleteById(10L);
	}

	@Test
	@WithMockUser(username = "user@test.com", roles = "USER")
	void deleteEvent_shouldReturn403_whenRoleIsUser() throws Exception {
		mockMvc.perform(delete("/api/v1/events/10")).andExpect(status().isForbidden());

		verify(eventRepository, never()).deleteById(10L);
	}

	@Test
	void deleteEvent_shouldReturn401_whenUnauthenticated() throws Exception {
		mockMvc.perform(delete("/api/v1/events/10")).andExpect(status().isUnauthorized());

		verify(eventRepository, never()).deleteById(10L);
	}

	@Test
	@WithMockUser(username = "organizer-a@test.com", roles = "ORGANIZER")
	void deleteEvent_shouldReturn404_whenEventDoesNotExist() throws Exception {
		mockMvc.perform(delete("/api/v1/events/99")).andExpect(status().isNotFound());

		verify(eventRepository, never()).deleteById(99L);
	}
}
