// Mirrors backend com.dashboard.modules.weather DTOs

export interface GeoResult {
  name: string;
  latitude: number;
  longitude: number;
  country: string;
  /** Region/state; absent for many small places. */
  admin1?: string;
}

export interface DayForecast {
  date: string; // plain calendar date, yyyy-MM-dd
  /** WMO weather code; see weatherCodeInfo() in WeatherWidget. */
  weatherCode: number;
  tempMax: number;
  tempMin: number;
  /** Max precipitation probability in %, absent where Open-Meteo has no data. */
  precipProbability?: number;
}

export interface Forecast {
  currentTemp: number;
  currentWeatherCode: number;
  /** Exactly three entries: today, tomorrow, the day after. */
  days: DayForecast[];
}
