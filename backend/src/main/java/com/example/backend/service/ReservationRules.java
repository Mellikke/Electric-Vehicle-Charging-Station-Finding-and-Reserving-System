package com.example.backend.service;

import com.example.backend.entity.ChargingUnits;
import com.example.backend.entity.Status;
import com.example.backend.entity.UnitStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

public final class ReservationRules {

    public static final ZoneId ZONE = ZoneId.of("Europe/Istanbul");

    public static final int SLOT_MINUTES = 15;

    public static final int MAX_DAYS_AHEAD = 7;

    public static final int CHECK_IN_WINDOW_MINUTES = 15;

    public static final List<Status> BLOCKING_STATUSES =
            List.of(Status.PENDING, Status.APPROVED, Status.IN_PROGRESS);

    private static final List<Integer> DURATIONS = List.of(15, 30, 60, 90, 120);

    private ReservationRules() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE).withNano(0);
    }

    public static List<Integer> durationOptions() {
        return DURATIONS;
    }

    public static boolean isReservable(ChargingUnits unit) {
        return unit.getStation().getOperator() != null
                && unit.getStatus() == UnitStatus.AVAILABLE
                && unit.getPricePerKwh() != null
                && unit.getPricePerKwh().compareTo(BigDecimal.ZERO) > 0;
    }
}
