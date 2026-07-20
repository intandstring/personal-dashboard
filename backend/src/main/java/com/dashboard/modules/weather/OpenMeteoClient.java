package com.dashboard.modules.weather;

import com.dashboard.core.error.UpstreamException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * The dashboard's only door to Open-Meteo. Any failure — network, non-2xx,
 * unparseable body — surfaces as {@link UpstreamException} (502), so callers
 * never see raw RestClient errors. Base URLs are properties so tests and the
 * local profile can point at a stub or a dead port.
 */
@Component
public class OpenMeteoClient {

    private final RestClient forecastClient;
    private final RestClient geocodingClient;

    public OpenMeteoClient(
            @Value("${weather.forecast-base-url:https://api.open-meteo.com}") String forecastBaseUrl,
            @Value("${weather.geocoding-base-url:https://geocoding-api.open-meteo.com}") String geocodingBaseUrl) {
        this.forecastClient = RestClient.builder().baseUrl(forecastBaseUrl).build();
        this.geocodingClient = RestClient.builder().baseUrl(geocodingBaseUrl).build();
    }

    public ForecastDto fetchForecast(double lat, double lon) {
        ForecastResponse response;
        try {
            response = forecastClient.get()
                    .uri(uri -> uri.path("/v1/forecast")
                            .queryParam("latitude", lat)
                            .queryParam("longitude", lon)
                            .queryParam("daily", "weather_code,temperature_2m_max,"
                                    + "temperature_2m_min,precipitation_probability_max")
                            .queryParam("current", "temperature_2m,weather_code")
                            .queryParam("timezone", "auto")
                            .queryParam("forecast_days", 3)
                            .build())
                    .retrieve()
                    .body(ForecastResponse.class);
        } catch (RestClientException e) {
            throw new UpstreamException("Weather service is unavailable", e);
        }
        if (response == null || response.current() == null || response.daily() == null
                || response.daily().time() == null) {
            throw new UpstreamException("Weather service returned an unexpected response", null);
        }
        return toDto(response);
    }

    public List<GeoResultDto> searchCities(String query) {
        GeocodingResponse response;
        try {
            response = geocodingClient.get()
                    .uri(uri -> uri.path("/v1/search")
                            .queryParam("name", query)
                            .queryParam("count", 5)
                            .queryParam("language", "en")
                            .queryParam("format", "json")
                            .build())
                    .retrieve()
                    .body(GeocodingResponse.class);
        } catch (RestClientException e) {
            throw new UpstreamException("City search is unavailable", e);
        }
        // Open-Meteo omits "results" entirely when nothing matches.
        return response == null || response.results() == null ? List.of() : response.results();
    }

    private static ForecastDto toDto(ForecastResponse response) {
        var daily = response.daily();
        List<ForecastDto.DayForecastDto> days = new ArrayList<>();
        for (int i = 0; i < daily.time().size(); i++) {
            days.add(new ForecastDto.DayForecastDto(
                    daily.time().get(i),
                    daily.weatherCode().get(i),
                    daily.tempMax().get(i),
                    daily.tempMin().get(i),
                    daily.precipProbability() == null ? null : daily.precipProbability().get(i)));
        }
        return new ForecastDto(
                response.current().temperature(), response.current().weatherCode(), days);
    }

    // Raw upstream shapes; parallel arrays are Open-Meteo's format, zipped in toDto.

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ForecastResponse(CurrentBlock current, DailyBlock daily) {

        @JsonIgnoreProperties(ignoreUnknown = true)
        record CurrentBlock(
                @JsonProperty("temperature_2m") double temperature,
                @JsonProperty("weather_code") int weatherCode) {}

        @JsonIgnoreProperties(ignoreUnknown = true)
        record DailyBlock(
                List<String> time,
                @JsonProperty("weather_code") List<Integer> weatherCode,
                @JsonProperty("temperature_2m_max") List<Double> tempMax,
                @JsonProperty("temperature_2m_min") List<Double> tempMin,
                @JsonProperty("precipitation_probability_max") List<Integer> precipProbability) {}
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GeocodingResponse(List<GeoResultDto> results) {}
}
