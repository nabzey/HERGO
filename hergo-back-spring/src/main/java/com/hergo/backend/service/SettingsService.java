package com.hergo.backend.service;

import com.hergo.backend.dto.response.SettingsResponse;
import com.hergo.backend.entity.User;
import com.hergo.backend.entity.UserSettings;
import com.hergo.backend.exception.BusinessException;
import com.hergo.backend.mapper.DtoMapper;
import com.hergo.backend.repository.UserSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class SettingsService {

    private static final Set<String> THEMES = Set.of("light", "dark", "auto");
    private static final Set<String> LANGUAGES = Set.of("fr", "en");

    private final UserSettingsRepository settingsRepository;
    private final DtoMapper mapper;

    @Transactional
    public SettingsResponse get(User user) {
        return mapper.toSettings(findOrCreate(user));
    }

    @Transactional
    public SettingsResponse update(User user, SettingsResponse req) {
        if (req.theme() != null && !THEMES.contains(req.theme())) throw new BusinessException("Thème invalide.");
        if (req.language() != null && !LANGUAGES.contains(req.language())) throw new BusinessException("Langue invalide.");
        UserSettings s = findOrCreate(user);
        s.setEmailNotifications(req.emailNotifications());
        s.setReservationNotifications(req.reservationNotifications());
        s.setDepartureReminders(req.departureReminders());
        s.setMonthlyNewsletter(req.monthlyNewsletter());
        if (req.language() != null) s.setLanguage(req.language());
        if (req.currency() != null) s.setCurrency(req.currency());
        if (req.theme() != null) s.setTheme(req.theme());
        return mapper.toSettings(settingsRepository.save(s));
    }

    private UserSettings findOrCreate(User user) {
        return settingsRepository.findByUserId(user.getId())
            .orElseGet(() -> settingsRepository.save(UserSettings.builder().user(user).build()));
    }
}
