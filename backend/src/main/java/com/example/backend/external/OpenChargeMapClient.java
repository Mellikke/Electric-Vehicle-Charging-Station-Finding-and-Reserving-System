package com.example.backend.external;

import com.example.backend.dto.ocm.OcmPoiDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class OpenChargeMapClient {

    private final RestClient restClient;

    public OpenChargeMapClient(@Value("${ocm.api.key}") String apiKey) {
        this.restClient = RestClient.builder()
                .baseUrl("https://api.openchargemap.io/v3")
                .defaultHeader("X-API-Key", apiKey)
                .build();
    }

    public List<OcmPoiDto> fetchStations(double latitude, double longitude, int distanceKm, int maxResults) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/poi")
                        .queryParam("output", "json")
                        .queryParam("countrycode", "TR")
                        .queryParam("latitude", latitude)
                        .queryParam("longitude", longitude)
                        .queryParam("distance", distanceKm)
                        .queryParam("distanceunit", "KM")
                        .queryParam("maxresults", maxResults)
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<List<OcmPoiDto>>() {});
    }
}