package com.example.backend.dto.ocm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OcmAddressInfoDto(
        @JsonProperty("Title") String title,
        @JsonProperty("AddressLine1") String addressLine1,
        @JsonProperty("Town") String town,
        @JsonProperty("Latitude") Double latitude,
        @JsonProperty("Longitude") Double longitude
) {
}