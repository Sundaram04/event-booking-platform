package com.eventbooking.event_booking_platform.dto;

import java.time.Instant;
import com.eventbooking.event_booking_platform.model.Events;

public record AdminEventResponse(Long id, String title, String date, String organizerEmail, boolean published,
        String moderationReason, String moderatedBy, Instant moderatedAt) {
    public static AdminEventResponse from(Events event) {
        return new AdminEventResponse(event.getId(), event.getTitle(), event.getDate(), event.getOrganizerEmail(),
                event.isPublished(), event.getModerationReason(), event.getModeratedBy(), event.getModeratedAt());
    }
}
