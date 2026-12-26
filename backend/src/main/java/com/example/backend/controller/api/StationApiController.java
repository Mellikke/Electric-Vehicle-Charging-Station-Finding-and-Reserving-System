package com.example.backend.controller.api;

import com.example.backend.dto.station.CityResponse;
import com.example.backend.dto.station.ConnectorTypeResponse;
import com.example.backend.dto.station.StationDetailResponse;
import com.example.backend.dto.station.StationSummaryResponse;
import com.example.backend.service.StationQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stations")
public class StationApiController {

    private final StationQueryService stationQueryService;

    public StationApiController(StationQueryService stationQueryService) {
        this.stationQueryService = stationQueryService;
    }

    @GetMapping
    public List<StationSummaryResponse> search(@RequestParam(required = false) String city,
                                               @RequestParam(required = false) String district,
                                               @RequestParam(required = false) String q,
                                               @RequestParam(required = false) Long connectorTypeId,
                                               @RequestParam(defaultValue = "false") boolean onlyReservable) {
        return stationQueryService.search(city, district, q, connectorTypeId, onlyReservable);
    }

    @GetMapping("/{id}")
    public StationDetailResponse detail(@PathVariable Long id) {
        return stationQueryService.getDetail(id);
    }

    @GetMapping("/cities")
    public List<CityResponse> cities() {
        return stationQueryService.getCities();
    }

    @GetMapping("/connector-types")
    public List<ConnectorTypeResponse> connectorTypes() {
        return stationQueryService.getConnectorTypes();
    }
}
