package com.hergo.backend.controller;

import com.hergo.backend.dto.response.SettingsResponse;
import com.hergo.backend.security.CurrentUserService;
import com.hergo.backend.service.SettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/settings")
@RequiredArgsConstructor
@Tag(name = "Paramètres")
public class SettingsController {

    private final SettingsService settingsService;
    private final CurrentUserService currentUser;

    @GetMapping
    @Operation(summary = "Lire mes préférences")
    public SettingsResponse get() {
        return settingsService.get(currentUser.get());
    }

    @PutMapping
    @Operation(summary = "Modifier mes préférences")
    public SettingsResponse update(@RequestBody SettingsResponse request) {
        return settingsService.update(currentUser.get(), request);
    }
}
