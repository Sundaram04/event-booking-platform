package com.eventbooking.event_booking_platform.controller;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.eventbooking.event_booking_platform.dto.AdminEventResponse;
import com.eventbooking.event_booking_platform.dto.VisibilityRequest;
import com.eventbooking.event_booking_platform.service.EventService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/events")
public class AdminEventController {
    private final EventService eventService;

    public AdminEventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public List<AdminEventResponse> list() {
        return eventService.getAdminEvents();
    }

    @PutMapping("/{id}/visibility")
    public AdminEventResponse changeVisibility(@PathVariable Long id, @Valid @RequestBody VisibilityRequest request,
            Authentication authentication) {
        return eventService.changeVisibility(id, request.published(), request.reason(), authentication.getName());
    }
}
