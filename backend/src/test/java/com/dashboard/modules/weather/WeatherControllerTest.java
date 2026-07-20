package com.dashboard.modules.weather;

import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.UpstreamException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WeatherController.class)
class WeatherControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WeatherService weatherService;

    @Test
    void forecastReturnsCurrentAndThreeDays() throws Exception {
        when(weatherService.forecast(52.52, 13.41)).thenReturn(new ForecastDto(21.3, 3, List.of(
                new ForecastDto.DayForecastDto("2026-07-20", 3, 24.1, 15.0, 10),
                new ForecastDto.DayForecastDto("2026-07-21", 61, 22.0, 14.2, 80),
                new ForecastDto.DayForecastDto("2026-07-22", 0, 26.5, 16.1, null))));

        mockMvc.perform(get("/api/weather/forecast?lat=52.52&lon=13.41"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentTemp").value(21.3))
                .andExpect(jsonPath("$.days.length()").value(3))
                .andExpect(jsonPath("$.days[1].weatherCode").value(61))
                // null precipitation is omitted, not sent as null
                .andExpect(jsonPath("$.days[2].precipProbability").doesNotExist());
    }

    @Test
    void forecastRejectsOutOfRangeLatitude() throws Exception {
        when(weatherService.forecast(anyDouble(), anyDouble()))
                .thenThrow(new BadRequestException("Latitude must be between -90 and 90"));

        mockMvc.perform(get("/api/weather/forecast?lat=91&lon=0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Latitude must be between -90 and 90"));
    }

    @Test
    void forecastMissingCoordinateIs400Not500() throws Exception {
        mockMvc.perform(get("/api/weather/forecast?lat=52.52"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void geocodeReturnsMatches() throws Exception {
        when(weatherService.geocode("berl")).thenReturn(List.of(
                new GeoResultDto("Berlin", 52.52, 13.41, "Germany", "Berlin")));

        mockMvc.perform(get("/api/weather/geocode?query=berl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Berlin"))
                .andExpect(jsonPath("$[0].latitude").value(52.52));
    }

    @Test
    void upstreamFailureMapsTo502() throws Exception {
        when(weatherService.forecast(anyDouble(), anyDouble()))
                .thenThrow(new UpstreamException("Weather service is unavailable", null));

        mockMvc.perform(get("/api/weather/forecast?lat=52.52&lon=13.41"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("Weather service is unavailable"));
    }
}
