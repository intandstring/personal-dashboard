package com.dashboard.modules.weather;

import com.dashboard.core.cache.TtlCache;
import com.dashboard.core.error.BadRequestException;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class WeatherService {

    private static final Duration CACHE_TTL = Duration.ofMinutes(15);
    private static final int CACHE_MAX = 100;

    private final OpenMeteoClient client;
    private final TtlCache<String, ForecastDto> cache;

    @Autowired
    public WeatherService(OpenMeteoClient client) {
        this(client, Clock.systemUTC());
    }

    WeatherService(OpenMeteoClient client, Clock clock) {
        this.client = client;
        this.cache = new TtlCache<>(clock, CACHE_TTL, CACHE_MAX);
    }

    /**
     * Cached per coordinate (rounded to ~1 km) for {@link #CACHE_TTL}, so every
     * open browser shares one upstream call per saved city rather than each
     * polling Open-Meteo on its own.
     */
    public ForecastDto forecast(double lat, double lon) {
        if (lat < -90 || lat > 90) {
            throw new BadRequestException("Latitude must be between -90 and 90");
        }
        if (lon < -180 || lon > 180) {
            throw new BadRequestException("Longitude must be between -180 and 180");
        }
        String key = "%.2f,%.2f".formatted(lat, lon);
        return cache.get(key, () -> client.fetchForecast(lat, lon));
    }

    public List<GeoResultDto> geocode(String query) {
        String trimmed = query == null ? "" : query.trim();
        if (trimmed.length() < 2) {
            throw new BadRequestException("City search needs at least 2 characters");
        }
        return client.searchCities(trimmed);
    }
}
