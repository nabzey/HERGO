package com.hergo.backend.dto.response;

import java.time.LocalDateTime;

public record PaymentResponse(
    Long id,
    Long idReservation,
    String paymentMethod,
    Double amount,
    String currency,
    String status,
    String transactionReference,
    LocalDateTime createdAt
) {}
