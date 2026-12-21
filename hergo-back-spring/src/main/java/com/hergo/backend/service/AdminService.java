package com.hergo.backend.service;

import com.hergo.backend.dto.response.StatisticsResponse;
import com.hergo.backend.dto.response.StatisticsResponse.MonthCount;
import com.hergo.backend.dto.response.StatisticsResponse.MonthTotal;
import com.hergo.backend.dto.response.StatisticsResponse.RoleCount;
import com.hergo.backend.entity.Reservation;
import com.hergo.backend.entity.enums.LogementStatus;
import com.hergo.backend.entity.enums.ReservationStatus;
import com.hergo.backend.repository.LogementRepository;
import com.hergo.backend.repository.ReservationRepository;
import com.hergo.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Indicateurs du tableau de bord administrateur (EF-12). */
@Service
@RequiredArgsConstructor
public class AdminService {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final int MONTHS = 6;

    private final UserRepository userRepository;
    private final LogementRepository logementRepository;
    private final ReservationRepository reservationRepository;

    @Transactional(readOnly = true)
    public StatisticsResponse getStatistics() {
        List<Reservation> reservations = reservationRepository.findAll();

        Map<String, Long> parMois = reservations.stream()
            .collect(Collectors.groupingBy(r -> r.getDateDebut().format(MONTH), TreeMap::new, Collectors.counting()));
        Map<String, Double> revenus = reservations.stream()
            .filter(r -> r.getStatut() == ReservationStatus.CONFIRME || r.getStatut() == ReservationStatus.TERMINE)
            .collect(Collectors.groupingBy(r -> r.getDateDebut().format(MONTH), TreeMap::new,
                Collectors.summingDouble(Reservation::getPrixTotal)));
        Map<String, Long> parRole = userRepository.findAll().stream()
            .collect(Collectors.groupingBy(u -> u.getRole().name(), Collectors.counting()));

        return new StatisticsResponse(
            userRepository.count(),
            logementRepository.count(),
            reservations.size(),
            logementRepository.findByStatut(LogementStatus.EN_ATTENTE).size(),
            parMois.entrySet().stream().map(e -> new MonthCount(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(MonthCount::month).reversed()).limit(MONTHS).toList(),
            revenus.entrySet().stream().map(e -> new MonthTotal(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(MonthTotal::month).reversed()).limit(MONTHS).toList(),
            parRole.entrySet().stream().map(e -> new RoleCount(e.getKey(), e.getValue())).toList()
        );
    }
}
