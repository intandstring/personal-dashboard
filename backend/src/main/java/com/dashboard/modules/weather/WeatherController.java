package com.dashboard.modules.weather;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/weather")
@RequiredArgsConstructor
public class WeatherController {

    private final WeatherService weatherService;

    @GetMapping("/forecast")
    public ForecastDto forecast(@RequestParam double lat, @RequestParam double lon) {
        return weatherService.forecast(lat, lon);
    }

    @GetMapping("/geocode")
    public List<GeoResultDto> geocode(@RequestParam String query) {
        return weatherService.geocode(query);
    }
}
