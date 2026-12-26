package com.example.backend.dto.ocm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OcmConnectionDto(
        @JsonProperty("ConnectionTypeID") Integer connectionTypeId,
        @JsonProperty("ConnectionType") OcmTitleDto connectionType,
        @JsonProperty("CurrentType") OcmTitleDto currentType,
        @JsonProperty("PowerKW") Double powerKw
) {
}