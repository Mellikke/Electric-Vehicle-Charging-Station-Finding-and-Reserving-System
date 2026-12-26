package com.example.backend.dto.station;

import java.util.List;

public record CityResponse(String city, List<String> districts) {
}
