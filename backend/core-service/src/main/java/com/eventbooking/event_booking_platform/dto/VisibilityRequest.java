package com.eventbooking.event_booking_platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VisibilityRequest(@NotNull Boolean published, @NotBlank @Size(max = 400) String reason) {}
