package com.example.backend.service;

import com.example.backend.dto.ocm.OcmConnectionDto;
import com.example.backend.dto.ocm.OcmPoiDto;
import com.example.backend.entity.ChargingType;
import com.example.backend.entity.ChargingUnits;
import com.example.backend.entity.ConnectorType;
import com.example.backend.entity.Station;
import com.example.backend.external.OpenChargeMapClient;
import com.example.backend.repository.ChargingUnitsRepository;
import com.example.backend.repository.ConnectorTypeRepository;
import com.example.backend.repository.StationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class StationImportService {

    private static final String UNKNOWN_DISTRICT = "Belirtilmemiş";

    private final OpenChargeMapClient openChargeMapClient;
    private final StationRepository stationRepository;
    private final ConnectorTypeRepository connectorTypeRepository;
    private final ChargingUnitsRepository chargingUnitsRepository;
    private final NormalizationService normalizationService;

    public StationImportService(OpenChargeMapClient openChargeMapClient,
                                StationRepository stationRepository,
                                ConnectorTypeRepository connectorTypeRepository,
                                ChargingUnitsRepository chargingUnitsRepository,
                                NormalizationService normalizationService) {
        this.openChargeMapClient = openChargeMapClient;
        this.stationRepository = stationRepository;
        this.connectorTypeRepository = connectorTypeRepository;
        this.chargingUnitsRepository = chargingUnitsRepository;
        this.normalizationService = normalizationService;
    }

    public record ImportResult(int added, int duplicates, int skipped) {
    }

    @Transactional
    public ImportResult importStations(String cityName, double latitude, double longitude, int distanceKm, int maxResults) {
        List<OcmPoiDto> pois = openChargeMapClient.fetchStations(latitude, longitude, distanceKm, maxResults);
        String city = normalizationService.displayName(cityName);

        List<Station> knownStations = new ArrayList<>(stationRepository.findByCityIgnoreCase(city));

        int added = 0;
        int duplicates = 0;
        int skipped = 0;

        for (OcmPoiDto poi : pois) {
            if (poi.addressInfo() == null
                    || poi.addressInfo().latitude() == null
                    || poi.addressInfo().longitude() == null) {
                skipped++;
                continue;
            }

            if (stationRepository.existsByOcmId(poi.id())) {
                skipped++;
                continue;
            }

            String name = poi.addressInfo().title() != null ? poi.addressInfo().title().trim() : "İsimsiz istasyon";
            double lat = poi.addressInfo().latitude();
            double lon = poi.addressInfo().longitude();

            if (isDuplicate(knownStations, name, lat, lon)) {
                duplicates++;
                continue;
            }

            Station station = new Station();
            station.setOcmId(poi.id());
            station.setName(name);
            station.setAddress(poi.addressInfo().addressLine1());
            station.setCity(city);
            station.setDistrict(resolveDistrict(poi.addressInfo().town(), city));
            station.setLatitude(lat);
            station.setLongitude(lon);
            stationRepository.save(station);
            knownStations.add(station);

            if (poi.connections() != null) {
                for (OcmConnectionDto connection : poi.connections()) {
                    if (connection.connectionTypeId() == null) {
                        continue;
                    }
                    ChargingUnits unit = new ChargingUnits();
                    unit.setStation(station);
                    unit.setConnectorType(findOrCreateConnectorType(connection));
                    unit.setPowerKw(connection.powerKw() != null
                            ? BigDecimal.valueOf(connection.powerKw())
                            : BigDecimal.ZERO);
                    chargingUnitsRepository.save(unit);
                }
            }

            added++;
        }

        return new ImportResult(added, duplicates, skipped);
    }

    private String resolveDistrict(String town, String city) {
        if (town == null || town.isBlank()) {
            return UNKNOWN_DISTRICT;
        }
        String cityKey = normalizationService.key(city);
        String withoutCity = Arrays.stream(town.trim().split("[\\s,/\\-]+"))
                .filter(word -> !word.isBlank())
                .filter(word -> !normalizationService.key(word).equals(cityKey))
                .collect(Collectors.joining(" "));

        return withoutCity.isBlank() ? UNKNOWN_DISTRICT : normalizationService.displayName(withoutCity);
    }

    private boolean isDuplicate(List<Station> knownStations, String name, double lat, double lon) {
        for (Station known : knownStations) {
            if (normalizationService.same(known.getName(), name)
                    && distanceInMeters(known.getLatitude(), known.getLongitude(), lat, lon) <= 100) {
                return true;
            }
        }
        return false;
    }

    private double distanceInMeters(double lat1, double lon1, double lat2, double lon2) {
        final double earthRadius = 6_371_000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return earthRadius * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private ConnectorType findOrCreateConnectorType(OcmConnectionDto connection) {
        return connectorTypeRepository.findByOcmId(connection.connectionTypeId())
                .orElseGet(() -> {
                    ConnectorType type = new ConnectorType();
                    type.setOcmId(connection.connectionTypeId());
                    type.setTitle(connection.connectionType() != null
                            ? connection.connectionType().title()
                            : "Bilinmeyen soket");
                    type.setChargingType(isDc(connection) ? ChargingType.DC : ChargingType.AC);
                    return connectorTypeRepository.save(type);
                });
    }

    private boolean isDc(OcmConnectionDto connection) {
        return connection.currentType() != null
                && connection.currentType().title() != null
                && connection.currentType().title().toUpperCase().contains("DC");
    }
}
