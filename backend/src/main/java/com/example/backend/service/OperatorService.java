package com.example.backend.service;

import com.example.backend.dto.operator.UpdateUnitRequest;
import com.example.backend.dto.station.StationDetailResponse;
import com.example.backend.dto.station.UnitResponse;
import com.example.backend.entity.ChargingUnits;
import com.example.backend.entity.User;
import com.example.backend.exception.ForbiddenOperationException;
import com.example.backend.repository.ChargingUnitsRepository;
import com.example.backend.repository.StationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.List;

@Service
public class OperatorService {

    private final StationRepository stationRepository;
    private final ChargingUnitsRepository chargingUnitsRepository;
    private final StationQueryService stationQueryService;

    public OperatorService(StationRepository stationRepository,
                           ChargingUnitsRepository chargingUnitsRepository,
                           StationQueryService stationQueryService) {
        this.stationRepository = stationRepository;
        this.chargingUnitsRepository = chargingUnitsRepository;
        this.stationQueryService = stationQueryService;
    }

    @Transactional(readOnly = true)
    public List<StationDetailResponse> getOperatorStations(User operator) {
        return stationRepository.findByOperator(operator).stream()
                .map(stationQueryService::toDetail)
                .toList();
    }

    @Transactional
    public UnitResponse updateUnit(User operator, Long unitId, UpdateUnitRequest request) {
        ChargingUnits unit = chargingUnitsRepository.findById(unitId)
                .orElseThrow(() -> new IllegalArgumentException("Şarj ünitesi bulunamadı."));

        User stationOperator = unit.getStation().getOperator();
        if (stationOperator == null || stationOperator.getId() != operator.getId()) {
            throw new ForbiddenOperationException("Bu ünite sizin istasyonunuza ait değil.");
        }

        unit.setPricePerKwh(request.pricePerKwh().setScale(2, RoundingMode.HALF_UP));
        unit.setStatus(request.status());
        return stationQueryService.toUnitResponse(unit, true);
    }
}
