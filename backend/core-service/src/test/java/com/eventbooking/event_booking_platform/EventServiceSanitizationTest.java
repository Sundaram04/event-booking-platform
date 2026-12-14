package com.eventbooking.event_booking_platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.eventbooking.event_booking_platform.model.Events;
import com.eventbooking.event_booking_platform.repository.EventRepository;
import com.eventbooking.event_booking_platform.service.EventService;

@ExtendWith(MockitoExtension.class)
class EventServiceSanitizationTest {

	@Mock
	private EventRepository eventRepository;

	@Mock
	private RedisTemplate<String, Object> redisTemplate;

	@InjectMocks
	private EventService eventService;

	private Authentication organizer;

	@BeforeEach
	void setUp() {
		organizer = new UsernamePasswordAuthenticationToken("org@test.com", null,
				List.of(new SimpleGrantedAuthority("ROLE_ORGANIZER")));
	}

	private EventRequest request(String title, String description, String location) {
		EventRequest request = new EventRequest();
		request.setTitle(title);
		request.setDescription(description);
		request.setDate("2099-01-01");
		request.setLocation(location);
		request.setPrice(100);
		request.setCapacity(50);
		return request;
	}

	private Events existingEvent() {
		Events event = new Events();
		event.setId(7L);
		event.setTitle("Old title");
		event.setDescription("Old description");
		event.setDate("2099-01-01");
		event.setLocation("Pune");
		event.setOrganizerEmail("org@test.com");
		event.setCapacity(50);
		return event;
	}

	private Events captureSaved() {
		ArgumentCaptor<Events> captor = ArgumentCaptor.forClass(Events.class);
		verify(eventRepository).save(captor.capture());
		return captor.getValue();
	}

	@Test
	void createEvent_shouldStripMarkupFromTitleDescriptionAndLocation() {
		when(eventRepository.save(any(Events.class))).thenAnswer(inv -> inv.getArgument(0));

		EventResponse response = eventService.createEvent(request("Fest<script>alert(1)</script>",
				"Great <img src=x onerror=alert(1)>show <b>live</b>", "Hall <svg onload=alert(1)>A"), organizer);

		Events saved = captureSaved();
		assertThat(saved.getTitle()).isEqualTo("Fest");
		assertThat(saved.getDescription()).isEqualTo("Great show live");
		assertThat(saved.getLocation()).isEqualTo("Hall A");
		assertThat(response.getTitle()).isEqualTo("Fest");
		assertThat(response.getDescription()).doesNotContain("<", "onerror");
		assertThat(response.getLocation()).doesNotContain("<", "onload");
	}

	@Test
	void createEvent_shouldKeepOrdinaryTextIntact() {
		when(eventRepository.save(any(Events.class))).thenAnswer(inv -> inv.getArgument(0));

		eventService.createEvent(request("Rock & Roll Night", "Bands, food & fun. Entry: ₹999 (50% off)",
				"St. Mary's Hall, Mumbai"), organizer);

		Events saved = captureSaved();
		assertThat(saved.getTitle()).isEqualTo("Rock & Roll Night");
		assertThat(saved.getDescription()).isEqualTo("Bands, food & fun. Entry: ₹999 (50% off)");
		assertThat(saved.getLocation()).isEqualTo("St. Mary's Hall, Mumbai");
	}

	@Test
	void createEvent_shouldRejectTitleThatIsOnlyMarkup() {
		assertThrows(IllegalArgumentException.class,
				() -> eventService.createEvent(request("<script>alert(1)</script>", "desc", "Mumbai"), organizer));

		verify(eventRepository, never()).save(any());
	}

	@Test
	void createEvent_shouldAllowNullDescription() {
		when(eventRepository.save(any(Events.class))).thenAnswer(inv -> inv.getArgument(0));

		eventService.createEvent(request("Fest", null, "Mumbai"), organizer);

		assertThat(captureSaved().getDescription()).isNull();
	}

	@Test
	void updateEvent_shouldStripMarkupFromTitleDescriptionAndLocation() {
		when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(existingEvent()));
		when(eventRepository.save(any(Events.class))).thenAnswer(inv -> inv.getArgument(0));

		EventResponse response = eventService.updateEvent(7L, request("New<script>alert(1)</script> title",
				"<iframe src=//evil.example></iframe>Updated <i>text</i>", "<a href=\"javascript:x()\">Delhi</a>"),
				organizer);

		Events saved = captureSaved();
		assertThat(saved.getTitle()).isEqualTo("New title");
		assertThat(saved.getDescription()).isEqualTo("Updated text");
		assertThat(saved.getLocation()).isEqualTo("Delhi");
		assertThat(response.getDescription()).doesNotContain("<", "iframe");
	}

	@Test
	void updateEvent_shouldRejectLocationThatIsOnlyMarkup() {
		when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(existingEvent()));

		assertThrows(IllegalArgumentException.class,
				() -> eventService.updateEvent(7L, request("Title", "desc", "<script></script>"), organizer));

		verify(eventRepository, never()).save(any());
	}
}
