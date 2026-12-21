package com.hergo.backend.dto.response;

public record SettingsResponse(
    boolean emailNotifications,
    boolean reservationNotifications,
    boolean departureReminders,
    boolean monthlyNewsletter,
    String language,
    String currency,
    String theme
) {}
