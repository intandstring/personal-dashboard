import { useQuery } from "@tanstack/react-query";
import { api } from "./client";
import type { Forecast, GeoResult } from "./types/weather";

/**
 * City search for the location picker. The caller debounces; this only fires
 * at 2+ characters (the backend rejects shorter queries anyway).
 */
export function useCitySearch(query: string) {
  const trimmed = query.trim();
  return useQuery({
    queryKey: ["weather-geocode", trimmed],
    queryFn: () =>
      api<GeoResult[]>(`/api/weather/geocode?query=${encodeURIComponent(trimmed)}`),
    enabled: trimmed.length >= 2,
    staleTime: 5 * 60 * 1000,
  });
}

/**
 * Three-day forecast. The backend caches upstream calls for 15 min; matching
 * staleTime here means a refocus/remount inside that window doesn't even hit
 * our own API, and the interval keeps an always-open dashboard current.
 */
export function useForecast(location: GeoResult | null) {
  return useQuery({
    queryKey: ["weather-forecast", location?.latitude, location?.longitude],
    queryFn: () =>
      api<Forecast>(`/api/weather/forecast?lat=${location!.latitude}&lon=${location!.longitude}`),
    enabled: location !== null,
    staleTime: 15 * 60 * 1000,
    refetchInterval: 30 * 60 * 1000,
  });
}
