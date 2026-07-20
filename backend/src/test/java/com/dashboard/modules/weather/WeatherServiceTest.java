package com.dashboard.modules.weather;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dashboard.core.error.BadRequestException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WeatherServiceTest {

    private final OpenMeteoClient client = mock(OpenMeteoClient.class);
    private final Clock clock = mock(Clock.class);
    private final WeatherService service = new WeatherService(client, clock);

    private Instant now = Instant.parse("2026-07-20T12:00:00Z");

    private final ForecastDto forecast = new ForecastDto(21.3, 3, List.of(
            new ForecastDto.DayForecastDto("2026-07-20", 3, 24.1, 15.0, 10)));

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenAnswer(invocation -> now);
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
    }

    @Test
    void cachesForecastForFifteenMinutes() {
        when(client.fetchForecast(52.52, 13.41)).thenReturn(forecast);

        assertThat(service.forecast(52.52, 13.41)).isEqualTo(forecast);
        now = now.plus(Duration.ofMinutes(14));
        assertThat(service.forecast(52.52, 13.41)).isEqualTo(forecast);

        verify(client, times(1)).fetchForecast(52.52, 13.41);
    }

    @Test
    void refetchesAfterExpiry() {
        when(client.fetchForecast(52.52, 13.41)).thenReturn(forecast);

        service.forecast(52.52, 13.41);
        now = now.plus(Duration.ofMinutes(16));
        service.forecast(52.52, 13.41);

        verify(client, times(2)).fetchForecast(52.52, 13.41);
    }

    @Test
    void distinctCoordinatesAreCachedSeparately() {
        when(client.fetchForecast(anyDouble(), anyDouble())).thenReturn(forecast);

        service.forecast(52.52, 13.41);
        service.forecast(48.85, 2.35);

        verify(client, times(2)).fetchForecast(anyDouble(), anyDouble());
    }

    @Test
    void rejectsOutOfRangeCoordinatesWithoutCallingUpstream() {
        assertThatThrownBy(() -> service.forecast(91, 0))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Latitude");
        assertThatThrownBy(() -> service.forecast(0, -181))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Longitude");

        verify(client, never()).fetchForecast(anyDouble(), anyDouble());
    }

    @Test
    void geocodeTrimsAndRequiresTwoCharacters() {
        when(client.searchCities("Berlin")).thenReturn(List.of());

        assertThat(service.geocode("  Berlin  ")).isEmpty();
        verify(client).searchCities("Berlin");

        assertThatThrownBy(() -> service.geocode(" a "))
                .isInstanceOf(BadRequestException.class);
        verify(client, times(1)).searchCities(anyString());
    }
}
