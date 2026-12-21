package com.hergo.backend.dto.response;

import java.time.LocalDateTime;

/** "lu" et "read" portent la même valeur : le front utilise les deux noms. */
public record NotificationResponse(Long id, String message, String type, boolean lu, boolean read, LocalDateTime createdAt) {}
