package com.hergo.backend.controller;

import com.hergo.backend.dto.request.MobileMoneyRequest;
import com.hergo.backend.dto.request.PaymentIntentRequest;
import com.hergo.backend.security.CurrentUserService;
import com.hergo.backend.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
@Tag(name = "Paiements (simulés)")
public class PaymentController {

    private final PaymentService paymentService;
    private final CurrentUserService currentUser;

    @GetMapping
    @Operation(summary = "Lister mes paiements")
    public Map<String, Object> getAll() {
        return Map.of("payments", paymentService.getForUser(currentUser.get()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un paiement")
    public Map<String, Object> getById(@PathVariable Long id) {
        return Map.of("payment", paymentService.getById(id, currentUser.get()));
    }

    @PostMapping("/create-intent")
    @Operation(summary = "Calculer le montant à payer (total ou acompte de 30 %)")
    public Map<String, Object> createIntent(@Valid @RequestBody PaymentIntentRequest request) {
        return paymentService.createPaymentIntent(request.reservationId(), request.paymentType(), currentUser.get());
    }

    @PostMapping("/simulate-mobile-money")
    @Operation(summary = "Simuler un paiement Wave ou Orange Money (confirme la réservation)")
    public Map<String, Object> simulateMobileMoney(@Valid @RequestBody MobileMoneyRequest request) {
        return paymentService.simulateMobileMoney(request, currentUser.get());
    }
}
