package com.example.backend.service;

import com.example.backend.dto.station.CityResponse;
import com.example.backend.dto.station.ConnectorTypeResponse;
import com.example.backend.dto.station.StationDetailResponse;
import com.example.backend.dto.station.StationSummaryResponse;
import com.example.backend.dto.station.TimeRangeResponse;
import com.example.backend.dto.station.UnitResponse;
import com.example.backend.entity.ChargingUnits;
import com.example.backend.entity.Station;
import com.example.backend.repository.ChargingUnitsRepository;
import com.example.backend.repository.ConnectorTypeRepository;
import com.example.backend.repository.ReservationRepository;
import com.example.backend.repository.StationRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class StationQueryService {

    private static final String UNKNOWN_DISTRICT = "Belirtilmemiş";
    private static final Collator TR_COLLATOR = Collator.getInstance(Locale.forLanguageTag("tr"));

    private final StationRepository stationRepository;
    private final ChargingUnitsRepository chargingUnitsRepository;
    private final ConnectorTypeRepository connectorTypeRepository;
    private final ReservationRepository reservationRepository;
    private final NormalizationService normalizationService;

    public StationQueryService(StationRepository stationRepository,
                               ChargingUnitsRepository chargingUnitsRepository,
                               ConnectorTypeRepository connectorTypeRepository,
                               ReservationRepository reservationRepository,
                               NormalizationService normalizationService) {
        this.stationRepository = stationRepository;
        this.chargingUnitsRepository = chargingUnitsRepository;
        this.connectorTypeRepository = connectorTypeRepository;
        this.reservationRepository = reservationRepository;
        this.normalizationService = normalizationService;
    }

    public List<StationSummaryResponse> search(String city, String district, String query,
                                               Long connectorTypeId, boolean onlyReservable) {
        Map<Long, List<ChargingUnits>> unitsByStation = chargingUnitsRepository.findAllWithStationAndConnectorType()
                .stream()
                .collect(Collectors.groupingBy(unit -> unit.getStation().getId()));

        String districtKey = normalizationService.key(district);
        String queryKey = normalizationService.key(query);

        return stationRepository.findAll(Sort.by("city", "name")).stream()
                .filter(station -> isBlank(city) || normalizationService.same(station.getCity(), city))
                .filter(station -> districtKey.isEmpty()
                        || normalizationService.key(station.getDistrict()).contains(districtKey))
                .filter(station -> queryKey.isEmpty()
                        || normalizationService.key(station.getName()).contains(queryKey))
                .filter(station -> connectorTypeId == null
                        || unitsByStation.getOrDefault(station.getId(), List.of()).stream()
                        .anyMatch(unit -> connectorTypeId.equals(unit.getConnectorType().getId())))
                .map(station -> toSummary(station, unitsByStation.getOrDefault(station.getId(), List.of())))
                .filter(summary -> !onlyReservable || summary.reservable())
                .toList();
    }

    public StationDetailResponse getDetail(Long stationId) {
        Station station = stationRepository.findById(stationId)
                .orElseThrow(() -> new IllegalArgumentException("İstasyon bulunamadı."));
        return toDetail(station);
    }

    public List<CityResponse> getCities() {
        Map<String, Set<String>> districtsByCity = new TreeMap<>(TR_COLLATOR);
        for (Station station : stationRepository.findAll()) {
            if (isBlank(station.getCity())) {
                continue;
            }
            String district = isBlank(station.getDistrict()) ? UNKNOWN_DISTRICT : station.getDistrict();
            districtsByCity.computeIfAbsent(station.getCity(), key -> new TreeSet<>(TR_COLLATOR)).add(district);
        }
        return districtsByCity.entrySet().stream()
                .map(entry -> new CityResponse(entry.getKey(), List.copyOf(entry.getValue())))
                .toList();
    }

    public List<ConnectorTypeResponse> getConnectorTypes() {
        return connectorTypeRepository.findAll(Sort.by("title")).stream()
                .map(type -> new ConnectorTypeResponse(type.getId(), type.getTitle(), type.getChargingType()))
                .toList();
    }

    public StationDetailResponse toDetail(Station station) {
        List<UnitResponse> units = chargingUnitsRepository.findByStationWithConnectorType(station).stream()
                .map(unit -> toUnitResponse(unit, true))
                .toList();

        return new StationDetailResponse(
                station.getId(),
                station.getName(),
                station.getAddress(),
                station.getCity(),
                station.getDistrict(),
                station.getLatitude(),
                station.getLongitude(),
                station.getOperator() != null,
                units
        );
    }

    public UnitResponse toUnitResponse(ChargingUnits unit, boolean includeBusySlots) {
        List<TimeRangeResponse> busySlots = List.of();
        if (includeBusySlots) {
            busySlots = reservationRepository
                    .findByChargingUnitsAndStatusInAndEndTimeAfterOrderByStartTimeAsc(
                            unit, ReservationRules.BLOCKING_STATUSES, ReservationRules.now())
                    .stream()
                    .map(reservation -> new TimeRangeResponse(reservation.getStartTime(), reservation.getEndTime()))
                    .toList();
        }

        return new UnitResponse(
                unit.getId(),
                unit.getConnectorType().getTitle(),
                unit.getConnectorType().getChargingType(),
                unit.getPowerKw(),
                unit.getPricePerKwh(),
                unit.getStatus(),
                ReservationRules.isReservable(unit),
                ReservationRules.durationOptions(),
                busySlots
        );
    }

    private StationSummaryResponse toSummary(Station station, List<ChargingUnits> units) {
        List<String> connectorTypes = units.stream()
                .map(unit -> unit.getConnectorType().getTitle())
                .distinct()
                .sorted()
                .toList();

        BigDecimal maxPowerKw = units.stream()
                .map(ChargingUnits::getPowerKw)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);

        return new StationSummaryResponse(
                station.getId(),
                station.getName(),
                station.getAddress(),
                station.getCity(),
                station.getDistrict(),
                station.getLatitude(),
                station.getLongitude(),
                station.getOperator() != null,
                units.stream().anyMatch(ReservationRules::isReservable),
                units.size(),
                connectorTypes,
                maxPowerKw
        );
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
