package com.eventbooking.event_booking_platform.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.eventbooking.event_booking_platform.EventRequest;
import com.eventbooking.event_booking_platform.EventResponse;
import com.eventbooking.event_booking_platform.dto.AdminEventResponse;
import com.eventbooking.event_booking_platform.dto.PageResponse;
import com.eventbooking.event_booking_platform.exception.EventNotEditableException;
import com.eventbooking.event_booking_platform.exception.ResourceNotFoundException;
import com.eventbooking.event_booking_platform.model.Events;
import com.eventbooking.event_booking_platform.repository.BookingRepository;
import com.eventbooking.event_booking_platform.repository.EventRepository;
import com.eventbooking.event_booking_platform.repository.EventSpecification;
import com.eventbooking.event_booking_platform.security.InputSanitizer;

@Service
public class EventService {
    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;

    public EventService(EventRepository eventRepository, BookingRepository bookingRepository) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
    }

    private EventResponse toResponse(Events event) {
        EventResponse response = new EventResponse(event.getId(), event.getTitle(), event.getDescription(),
                event.getDate(), event.getLocation(), event.getPrice(), event.getCapacity());
        response.setAvailableSeats(event.getAvailableSeats());
        response.setPublished(event.isPublished());
        return response;
    }

    private String sanitizeRequired(String value, String fieldName) {
        String cleaned = InputSanitizer.sanitize(value);
        if (cleaned == null || cleaned.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank or contain only markup");
        }
        return cleaned;
    }

    public PageResponse<EventResponse> getAllEvents(String location, String keyword, Double minPrice, Double maxPrice,
            String dateFrom, String dateTo, Pageable pageable) {
        Specification<Events> spec = Specification
                .where(EventSpecification.hasLocation(location).and(EventSpecification.titleContains(keyword)))
                .and(EventSpecification.priceBetween(minPrice, maxPrice))
                .and(EventSpecification.dateBetween(dateFrom, dateTo))
                .and((root, query, builder) -> builder.isTrue(root.get("published")));
        Page<Events> events = eventRepository.findAll(spec, pageable);
        return PageResponse.from(events.map(this::toResponse));
    }

    public EventResponse getEventById(Long id) {
        Events event = eventRepository.findById(id).filter(Events::isPublished)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id " + id));
        return toResponse(event);
    }

    public List<EventResponse> getOrganizerEvents(String organizerEmail) {
        return eventRepository.findByOrganizerEmailOrderByDateAsc(organizerEmail).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminEventResponse> getAdminEvents() {
        return eventRepository.findAll(Sort.by("date", "id")).stream().map(AdminEventResponse::from).toList();
    }

    @Transactional
    public AdminEventResponse changeVisibility(Long id, boolean published, String reason, String moderator) {
        Events event = eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id " + id));
        if (event.isPublished() == published) throw new EventNotEditableException("This event already has that visibility.");
        String note = sanitizeRequired(reason, "Reason");
        if (note.length() > 400) throw new IllegalArgumentException("The moderation reason must be at most 400 characters.");
        event.changeVisibility(published, note, moderator, Instant.now());
        return AdminEventResponse.from(eventRepository.save(event));
    }

    public EventResponse createEvent(EventRequest request, Authentication authentication) {
        Events event = new Events();
        applyDetails(event, request);
        event.setOrganizerEmail(authentication.getName());
        event.setAvailableSeats(request.getCapacity());
        return toResponse(eventRepository.save(event));
    }

    @Transactional
    public EventResponse updateEvent(Long id, EventRequest request, Authentication authentication) {
        Events event = lockOwnedEvent(id, authentication);
        if (LocalDate.parse(event.getDate()).isBefore(LocalDate.now())) {
            throw new EventNotEditableException("Cannot update an event that has already started.");
        }
        int reserved = event.getCapacity() - event.getAvailableSeats();
        if (request.getCapacity() < reserved) {
            throw new EventNotEditableException("Capacity cannot be lower than the number of seats booked.");
        }
        applyDetails(event, request);
        event.setAvailableSeats(request.getCapacity() - reserved);
        return toResponse(eventRepository.save(event));
    }

    @Transactional
    public void deleteEvent(Long id, Authentication authentication) {
        lockOwnedEvent(id, authentication);
        if (bookingRepository.existsByEventId(id)) {
            throw new EventNotEditableException("This event has tickets attached.");
        }
        eventRepository.deleteById(id);
    }

    private Events lockOwnedEvent(Long id, Authentication authentication) {
        Events event = eventRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id " + id));
        boolean admin = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!admin && !authentication.getName().equals(event.getOrganizerEmail())) {
            throw new AccessDeniedException("You can manage your own events only.");
        }
        return event;
    }

    private void applyDetails(Events event, EventRequest request) {
        event.setTitle(sanitizeRequired(request.getTitle(), "Title"));
        event.setDescription(InputSanitizer.sanitize(request.getDescription()));
        String date = sanitizeRequired(request.getDate(), "Date");
        try {
            event.setDate(LocalDate.parse(date).toString());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Enter a valid date in YYYY-MM-DD format.");
        }
        event.setLocation(sanitizeRequired(request.getLocation(), "Location"));
        event.setPrice(request.getPrice());
        event.setCapacity(request.getCapacity());
    }
}
