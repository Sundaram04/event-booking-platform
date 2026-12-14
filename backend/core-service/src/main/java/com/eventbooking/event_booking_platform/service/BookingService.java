package com.eventbooking.event_booking_platform.service;

import org.springframework.stereotype.Service;
import org.springframework.kafka.core.KafkaTemplate;

import com.eventbooking.event_booking_platform.client.UserServiceClient;
import com.eventbooking.event_booking_platform.dto.BookingCreatedEvent;
import org.springframework.transaction.annotation.Transactional;

import com.eventbooking.event_booking_platform.dto.BookingResponse;
import com.eventbooking.event_booking_platform.dto.UserSummaryResponse;
import com.eventbooking.event_booking_platform.entity.Booking;
import com.eventbooking.event_booking_platform.entity.BookingStatus;
import com.eventbooking.event_booking_platform.exception.ResourceNotFoundException;
import com.eventbooking.event_booking_platform.exception.InsufficientSeatsException;
import com.eventbooking.event_booking_platform.exception.InvalidBookingException;
import com.eventbooking.event_booking_platform.model.Events;
import com.eventbooking.event_booking_platform.repository.BookingRepository;
import com.eventbooking.event_booking_platform.repository.EventRepository;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.*;

@Service
public class BookingService {
	private static final Logger log = LoggerFactory.getLogger(BookingService.class);

	private final BookingRepository bookingRepository;
	private final EventRepository eventRepository;
	private final UserServiceClient userServiceClient;

	private final KafkaTemplate<String, BookingCreatedEvent> kafkaTemplate;

	
	

	public BookingService(BookingRepository bookingRepository, EventRepository eventRepository,
			UserServiceClient userServiceClient, KafkaTemplate<String, BookingCreatedEvent> kafkaTemplate) {
		super();
		this.bookingRepository = bookingRepository;
		this.eventRepository = eventRepository;
		this.userServiceClient = userServiceClient;
		this.kafkaTemplate = kafkaTemplate;
	}

	private BookingResponse toResponse(Booking booking) {
		BookingResponse response = new BookingResponse(booking.getId(), booking.getEvent().getId(), booking.getUserEmail(),
				booking.getSeatsBooked(), booking.getStatus().toString(), booking.getBookedAt());
		response.setEventTitle(booking.getEvent().getTitle());
		return response;
	}

	@Transactional(readOnly = true)
	public List<BookingResponse> getTickets(String userEmail) {
		return bookingRepository.findByUserEmailOrderByBookedAtDesc(userEmail).stream().map(this::toResponse).toList();
	}

	@Transactional
	public BookingResponse createBooking(Long eventId, Long userId, String userEmail, int seatsRequested) {
		
		UserSummaryResponse user = userServiceClient.getUser(userId);
		
		if (!user.isActive()) {
	        throw new InvalidBookingException("User account is not active");
	    }
		
		Events eventEntity = eventRepository.findByIdForUpdate(eventId)
				.orElseThrow(() -> new ResourceNotFoundException("Event not Found: " + eventId));

		if (!eventEntity.isPublished()) {
			throw new ResourceNotFoundException("Event not found with id " + eventId);
		}

		if (eventEntity.getAvailableSeats() < seatsRequested) {
			log.warn("Booking Rejected - eventId={}, requested={}, available={}", eventId, seatsRequested,
					eventEntity.getAvailableSeats());

			throw new InsufficientSeatsException("Only " + eventEntity.getAvailableSeats() + " seats left");
		}

		eventEntity.setAvailableSeats(eventEntity.getAvailableSeats() - seatsRequested);
		eventRepository.save(eventEntity);

		Booking booking = new Booking();
		booking.setEvent(eventEntity);
		booking.setUserEmail(userEmail);
		booking.setSeatsBooked(seatsRequested);
		booking.setStatus(BookingStatus.CONFIRMED);
		booking.setBookedAt(LocalDateTime.now());

		Booking saved = bookingRepository.save(booking);
		log.info("Booking Confirmed - bookingId={}, eventId={}, user={}, seats={}", saved.getId(), eventId, userEmail,
				seatsRequested);

		BookingCreatedEvent bookingCreatedEvent = new BookingCreatedEvent(saved.getId(), eventId, userEmail,
				seatsRequested, saved.getBookedAt());

		kafkaTemplate.send("booking-created", saved.getId().toString(), bookingCreatedEvent);
		return toResponse(saved);

	}

}
