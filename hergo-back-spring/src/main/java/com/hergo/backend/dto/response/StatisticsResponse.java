package com.hergo.backend.dto.response;

import java.util.List;

public record StatisticsResponse(
    long userCount,
    long logementCount,
    long reservationCount,
    long pendingLogementCount,
    List<MonthCount> monthlyReservations,
    List<MonthTotal> monthlyRevenues,
    List<RoleCount> userByRole
) {
    public record MonthCount(String month, long count) {}
    public record MonthTotal(String month, double total) {}
    public record RoleCount(String role, long count) {}
}
