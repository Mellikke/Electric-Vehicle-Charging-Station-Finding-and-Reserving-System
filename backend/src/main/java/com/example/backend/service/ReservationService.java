package com.example.backend.service;

import com.example.backend.dto.reservation.ChargingLogResponse;
import com.example.backend.dto.reservation.CreateReservationRequest;
import com.example.backend.dto.reservation.ReservationResponse;
import com.example.backend.entity.ChargingLog;
import com.example.backend.entity.ChargingUnits;
import com.example.backend.entity.ConnectorType;
import com.example.backend.entity.Reservation;
import com.example.backend.entity.Station;
import com.example.backend.entity.Status;
import com.example.backend.entity.User;
import com.example.backend.exception.ForbiddenOperationException;
import com.example.backend.repository.ChargingLogRepository;
import com.example.backend.repository.ChargingUnitsRepository;
import com.example.backend.repository.ReservationRepository;
import com.example.backend.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final ChargingUnitsRepository chargingUnitsRepository;
    private final ChargingLogRepository chargingLogRepository;
    private final ReviewRepository reviewRepository;

    public ReservationService(ReservationRepository reservationRepository,
                              ChargingUnitsRepository chargingUnitsRepository,
                              ChargingLogRepository chargingLogRepository,
                              ReviewRepository reviewRepository) {
        this.reservationRepository = reservationRepository;
        this.chargingUnitsRepository = chargingUnitsRepository;
        this.chargingLogRepository = chargingLogRepository;
        this.reviewRepository = reviewRepository;
    }

    @Transactional
    public ReservationResponse create(User user, CreateReservationRequest request) {
        ChargingUnits unit = chargingUnitsRepository.findById(request.unitId())
                .orElseThrow(() -> new IllegalArgumentException("Şarj ünitesi bulunamadı."));

        if (!ReservationRules.isReservable(unit)) {
            throw new IllegalArgumentException("Bu ünite şu anda rezervasyona açık değil.");
        }

        if (!ReservationRules.durationOptions().contains(request.durationMinutes())) {
            throw new IllegalArgumentException("Geçersiz bir süre seçildi.");
        }

        LocalDateTime start = request.startTime().withSecond(0).withNano(0);
        if (start.getMinute() % ReservationRules.SLOT_MINUTES != 0) {
            throw new IllegalArgumentException("Başlangıç saati 15 dakikalık aralıklarla seçilmelidir.");
        }

        LocalDateTime now = ReservationRules.now();
        if (!start.isAfter(now)) {
            throw new IllegalArgumentException("Geçmiş bir saat için rezervasyon yapılamaz.");
        }
        if (start.isAfter(now.plusDays(ReservationRules.MAX_DAYS_AHEAD))) {
            throw new IllegalArgumentException("En fazla 7 gün sonrası için rezervasyon yapılabilir.");
        }

        LocalDateTime end = start.plusMinutes(request.durationMinutes());

        boolean overlaps = reservationRepository.existsByChargingUnitsAndStatusInAndStartTimeBeforeAndEndTimeAfter(
                unit, ReservationRules.BLOCKING_STATUSES, end, start);
        if (overlaps) {
            throw new IllegalStateException("Seçilen saatte bu ünite dolu. Lütfen başka bir saat seçin.");
        }

        Reservation reservation = new Reservation();
        reservation.setUser(user);
        reservation.setChargingUnits(unit);
        reservation.setStartTime(start);
        reservation.setEndTime(end);
        reservation.setStatus(Status.PENDING);
        reservationRepository.save(reservation);

        return toResponse(reservation, now);
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> getUserReservations(User user) {
        LocalDateTime now = ReservationRules.now();
        return reservationRepository.findByUserOrderByStartTimeDesc(user).stream()
                .map(reservation -> toResponse(reservation, now))
                .toList();
    }

    @Transactional
    public ReservationResponse cancel(User user, Long reservationId) {
        Reservation reservation = findOwnedReservation(user, reservationId);
        LocalDateTime now = ReservationRules.now();

        if (reservation.getStatus() != Status.PENDING && reservation.getStatus() != Status.APPROVED) {
            throw new IllegalStateException("Bu rezervasyon iptal edilemez.");
        }
        if (!reservation.getStartTime().isAfter(now)) {
            throw new IllegalStateException("Başlamış bir rezervasyon iptal edilemez.");
        }

        reservation.setStatus(Status.CANCELLED);
        return toResponse(reservation, now);
    }

    @Transactional
    public ReservationResponse checkIn(User user, Long reservationId) {
        Reservation reservation = findOwnedReservation(user, reservationId);
        LocalDateTime now = ReservationRules.now();

        if (reservation.getStatus() != Status.APPROVED) {
            throw new IllegalStateException("Sadece onaylanmış rezervasyonlarda giriş yapılabilir.");
        }
        if (now.isBefore(reservation.getStartTime())) {
            throw new IllegalStateException("Rezervasyon saatiniz henüz gelmedi, şarjı başlangıç saatinde başlatabilirsiniz.");
        }
        if (!isInCheckInWindow(reservation, now)) {
            throw new IllegalStateException("Şarj, başlangıç saatinden en geç 15 dakika sonrasına kadar başlatılabilir.");
        }

        reservation.setCheckedInAt(now);
        reservation.setStatus(Status.IN_PROGRESS);
        return toResponse(reservation, now);
    }

    @Transactional
    public ReservationResponse finish(User user, Long reservationId) {
        Reservation reservation = findOwnedReservation(user, reservationId);
        LocalDateTime now = ReservationRules.now();

        if (reservation.getStatus() != Status.IN_PROGRESS) {
            throw new IllegalStateException("Sadece şarjdaki bir rezervasyon bitirilebilir.");
        }

        complete(reservation, now);
        return toResponse(reservation, now);
    }

    @Transactional(readOnly = true)
    public List<ChargingLogResponse> getUserChargingLogs(User user) {
        return chargingLogRepository.findByUserOrderByStartTimeDesc(user).stream()
                .map(this::toChargingLogResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> getOperatorReservations(User operator) {
        LocalDateTime now = ReservationRules.now();
        return reservationRepository.findByChargingUnits_Station_OperatorOrderByStartTimeDesc(operator).stream()
                .map(reservation -> toResponse(reservation, now))
                .toList();
    }

    @Transactional
    public ReservationResponse approve(User operator, Long reservationId) {
        Reservation reservation = findOperatorReservation(operator, reservationId);
        LocalDateTime now = ReservationRules.now();

        if (!canDecide(reservation, now)) {
            throw new IllegalStateException("Bu talep artık onaylanamaz.");
        }

        reservation.setStatus(Status.APPROVED);
        return toResponse(reservation, now);
    }

    @Transactional
    public ReservationResponse reject(User operator, Long reservationId) {
        Reservation reservation = findOperatorReservation(operator, reservationId);
        LocalDateTime now = ReservationRules.now();

        if (reservation.getStatus() != Status.PENDING) {
            throw new IllegalStateException("Sadece onay bekleyen talepler reddedilebilir.");
        }

        reservation.setStatus(Status.REJECTED);
        return toResponse(reservation, now);
    }

    @Transactional
    public int markNoShows() {
        LocalDateTime limit = ReservationRules.now().minusMinutes(ReservationRules.CHECK_IN_WINDOW_MINUTES);
        List<Reservation> missed = reservationRepository.findByStatusAndStartTimeBefore(Status.APPROVED, limit);
        missed.forEach(reservation -> reservation.setStatus(Status.NO_SHOW));
        return missed.size();
    }

    @Transactional
    public int expirePendingRequests() {
        LocalDateTime limit = ReservationRules.now().minusMinutes(ReservationRules.CHECK_IN_WINDOW_MINUTES);
        List<Reservation> expired = reservationRepository.findByStatusAndStartTimeBefore(Status.PENDING, limit);
        expired.forEach(reservation -> reservation.setStatus(Status.EXPIRED));
        return expired.size();
    }

    @Transactional
    public int autoCompleteFinished() {
        List<Reservation> finished = reservationRepository
                .findByStatusAndEndTimeBefore(Status.IN_PROGRESS, ReservationRules.now());
        finished.forEach(reservation -> complete(reservation, reservation.getEndTime()));
        return finished.size();
    }

    private void complete(Reservation reservation, LocalDateTime finishedAt) {
        LocalDateTime start = reservation.getCheckedInAt() != null
                ? reservation.getCheckedInAt()
                : reservation.getStartTime();
        LocalDateTime end = finishedAt.isAfter(reservation.getEndTime()) ? reservation.getEndTime() : finishedAt;
        if (end.isBefore(start)) {
            end = start;
        }

        long minutes = Math.max(1, Duration.between(start, end).toMinutes());
        ChargingUnits unit = reservation.getChargingUnits();

        BigDecimal energyKwh = unit.getPowerKw()
                .multiply(BigDecimal.valueOf(minutes))
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        BigDecimal unitPrice = unit.getPricePerKwh() != null ? unit.getPricePerKwh() : BigDecimal.ZERO;
        BigDecimal totalCost = energyKwh.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);

        ChargingLog log = new ChargingLog();
        log.setUser(reservation.getUser());
        log.setChargingUnit(unit);
        log.setReservation(reservation);
        log.setStartTime(start);
        log.setEndTime(end);
        log.setEnergyKwh(energyKwh);
        log.setUnitPrice(unitPrice);
        log.setTotalCost(totalCost);
        chargingLogRepository.save(log);

        reservation.setStatus(Status.COMPLETED);
    }

    private Reservation findOwnedReservation(User user, Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new IllegalArgumentException("Rezervasyon bulunamadı."));
        if (reservation.getUser().getId() != user.getId()) {
            throw new ForbiddenOperationException("Bu rezervasyon size ait değil.");
        }
        return reservation;
    }

    private Reservation findOperatorReservation(User operator, Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new IllegalArgumentException("Rezervasyon bulunamadı."));
        User stationOperator = reservation.getChargingUnits().getStation().getOperator();
        if (stationOperator == null || stationOperator.getId() != operator.getId()) {
            throw new ForbiddenOperationException("Bu rezervasyon sizin istasyonunuza ait değil.");
        }
        return reservation;
    }

    private boolean isInCheckInWindow(Reservation reservation, LocalDateTime now) {
        LocalDateTime opens = reservation.getStartTime();
        LocalDateTime closes = reservation.getStartTime().plusMinutes(ReservationRules.CHECK_IN_WINDOW_MINUTES);
        return !now.isBefore(opens) && !now.isAfter(closes);
    }

    private boolean canDecide(Reservation reservation, LocalDateTime now) {
        return reservation.getStatus() == Status.PENDING
                && reservation.getStartTime().plusMinutes(ReservationRules.CHECK_IN_WINDOW_MINUTES).isAfter(now);
    }

    private ReservationResponse toResponse(Reservation reservation, LocalDateTime now) {
        ChargingUnits unit = reservation.getChargingUnits();
        Station station = unit.getStation();
        ConnectorType connectorType = unit.getConnectorType();
        User user = reservation.getUser();
        Status status = reservation.getStatus();

        boolean canCancel = (status == Status.PENDING || status == Status.APPROVED)
                && reservation.getStartTime().isAfter(now);
        boolean canCheckIn = status == Status.APPROVED && isInCheckInWindow(reservation, now);
        boolean canFinish = status == Status.IN_PROGRESS;

        Long chargedMinutes = null;
        BigDecimal chargedEnergy = null;
        BigDecimal chargedCost = null;
        boolean canReview = false;
        boolean reviewed = false;
        if (status == Status.COMPLETED) {
            reviewed = reviewRepository.findByUserAndStation(user, station).isPresent();
            boolean ownStation = station.getOperator() != null && station.getOperator().getId() == user.getId();
            canReview = !reviewed && !ownStation;

            ChargingLog log = chargingLogRepository.findByReservation(reservation).orElse(null);
            if (log != null) {
                chargedMinutes = Math.max(1, Duration.between(log.getStartTime(), log.getEndTime()).toMinutes());
                chargedEnergy = log.getEnergyKwh();
                chargedCost = log.getTotalCost();
            }
        }

        return new ReservationResponse(
                reservation.getId(),
                station.getId(),
                station.getName(),
                station.getCity(),
                station.getDistrict(),
                unit.getId(),
                connectorType.getTitle(),
                connectorType.getChargingType(),
                unit.getPowerKw(),
                unit.getPricePerKwh(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getCheckedInAt(),
                status,
                reservation.getCreatedAt(),
                user.getName() + " " + user.getSurname(),
                user.getEmail(),
                canCancel,
                canCheckIn,
                canFinish,
                canDecide(reservation, now),
                chargedMinutes,
                chargedEnergy,
                chargedCost,
                canReview,
                reviewed
        );
    }

    private ChargingLogResponse toChargingLogResponse(ChargingLog log) {
        ChargingUnits unit = log.getChargingUnit();
        Station station = unit.getStation();
        return new ChargingLogResponse(
                log.getId(),
                station.getName(),
                station.getCity(),
                station.getDistrict(),
                unit.getConnectorType().getTitle(),
                unit.getPowerKw(),
                log.getStartTime(),
                log.getEndTime(),
                log.getEnergyKwh(),
                log.getUnitPrice(),
                log.getTotalCost()
        );
    }
}
