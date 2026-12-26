package com.example.backend.dto.ocm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OcmTitleDto(
        @JsonProperty("ID") Integer id,
        @JsonProperty("Title") String title
) {
}