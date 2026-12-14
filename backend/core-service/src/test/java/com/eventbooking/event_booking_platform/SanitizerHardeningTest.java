package com.eventbooking.event_booking_platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.regex.Pattern;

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
import com.eventbooking.event_booking_platform.security.InputSanitizer;
import com.eventbooking.event_booking_platform.service.EventService;

@ExtendWith(MockitoExtension.class)
class SanitizerHardeningTest {

	// A browser starts a tag at "<" + letter or "</" + letter
	private static final Pattern TAG_START = Pattern.compile("<[A-Za-z]|</[A-Za-z]");

	@Mock
	private EventRepository eventRepository;

	@Mock
	private RedisTemplate<String, Object> redisTemplate;

	@InjectMocks
	private EventService eventService;

	private final Authentication organizer = new UsernamePasswordAuthenticationToken("org@test.com", null,
			List.of(new SimpleGrantedAuthority("ROLE_ORGANIZER")));

	@Test
	void sanitize_shouldNotLeaveTagStartForLayeredPayloadThatNeedsMoreThanThreePasses() {
		String payload = "!--<=&#x26;lt;<&#60;&#x26;lt;asvg onload=1&#x3c;&gt;img onerror=1 src=x&#60;>img onerror=1 src=x";

		assertThat(InputSanitizer.sanitize(payload)).doesNotContainPattern(TAG_START);
	}

	@Test
	void sanitize_shouldNeverReturnTagStart_forRandomNestedAndEncodedInputs() {
		String[] tokens = { "<", ">", "&lt;", "&gt;", "&amp;lt;", "&#60;", "&#x3c;", "&#x26;lt;", "script",
				"img onerror=1 src=x", "/", "a", "svg onload=1", "!--", "?", "&", "\"", "=", "<script>", "</script>",
				"<img src=x onerror=alert(1)>" };
		Random random = new Random(7);

		for (int i = 0; i < 100_000; i++) {
			StringBuilder input = new StringBuilder();
			int count = 1 + random.nextInt(16);
			for (int j = 0; j < count; j++) {
				input.append(tokens[random.nextInt(tokens.length)]);
			}
			String output;
			try {
				output = InputSanitizer.sanitize(input.toString());
			} catch (IllegalArgumentException rejected) {
				continue; // failing closed is acceptable
			}
			assertThat(output).as("input: %s", input).doesNotContainPattern(TAG_START);
		}
	}

	@Test
	void createEvent_shouldStripMarkupFromDate() {
		when(eventRepository.save(any(Events.class))).thenAnswer(inv -> inv.getArgument(0));

		eventService.createEvent(request("Fest", "<img src=x onerror=alert(1)>2099-01-01"), organizer);

		ArgumentCaptor<Events> captor = ArgumentCaptor.forClass(Events.class);
		verify(eventRepository).save(captor.capture());
		assertThat(captor.getValue().getDate()).isEqualTo("2099-01-01");
	}

	@Test
	void createEvent_shouldRejectDateThatIsOnlyMarkup() {
		assertThrows(IllegalArgumentException.class,
				() -> eventService.createEvent(request("Fest", "<script>alert(1)</script>"), organizer));

		verify(eventRepository, never()).save(any());
	}

	@Test
	void updateEvent_shouldStripMarkupFromDate() {
		Events existing = new Events();
		existing.setId(7L);
		existing.setDate("2099-01-01");
		existing.setOrganizerEmail("org@test.com");
		when(eventRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(existing));
		when(eventRepository.save(any(Events.class))).thenAnswer(inv -> inv.getArgument(0));

		eventService.updateEvent(7L, request("Fest", "2099-02-02<script>alert(1)</script>"), organizer);

		ArgumentCaptor<Events> captor = ArgumentCaptor.forClass(Events.class);
		verify(eventRepository).save(captor.capture());
		assertThat(captor.getValue().getDate()).isEqualTo("2099-02-02");
	}

	private EventRequest request(String title, String date) {
		EventRequest request = new EventRequest();
		request.setTitle(title);
		request.setDescription("desc");
		request.setDate(date);
		request.setLocation("Mumbai");
		request.setPrice(100);
		request.setCapacity(50);
		return request;
	}
}
