package com.dashboard.modules.weather;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * One city-search hit. Field names match Open-Meteo's geocoding response, so
 * this record binds the upstream JSON directly and is also our API's DTO.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GeoResultDto(
        String name,
        double latitude,
        double longitude,
        String country,
        String admin1   // region/state; null for many small places
) {}
