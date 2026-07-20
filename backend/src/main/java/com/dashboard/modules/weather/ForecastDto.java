package com.dashboard.modules.weather;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** Current conditions plus a fixed three-day daily forecast (today + 2), °C. */
public record ForecastDto(
        double currentTemp, int currentWeatherCode, List<DayForecastDto> days) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DayForecastDto(
            String date,               // plain calendar date, yyyy-MM-dd
            int weatherCode,           // WMO code; the frontend maps it to icon + label
            double tempMax,
            double tempMin,
            Integer precipProbability  // %, null where Open-Meteo has no data
    ) {}
}
