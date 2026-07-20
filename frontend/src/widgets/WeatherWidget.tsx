import { useEffect, useState } from "react";
import type { LucideIcon } from "lucide-react";
import {
  Cloud,
  CloudDrizzle,
  CloudFog,
  CloudLightning,
  CloudRain,
  CloudSnow,
  CloudSun,
  Droplets,
  MapPin,
  Pencil,
  Sun,
} from "lucide-react";
import { useCitySearch, useForecast } from "@/api/weather";
import type { DayForecast, GeoResult } from "@/api/types/weather";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";

const STORAGE_KEY = "weather-location";

function loadLocation(): GeoResult | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<GeoResult>;
    if (
      typeof parsed.name === "string" &&
      typeof parsed.latitude === "number" &&
      typeof parsed.longitude === "number" &&
      typeof parsed.country === "string"
    ) {
      return {
        name: parsed.name,
        latitude: parsed.latitude,
        longitude: parsed.longitude,
        country: parsed.country,
        ...(typeof parsed.admin1 === "string" ? { admin1: parsed.admin1 } : {}),
      };
    }
  } catch {
    // corrupted storage; fall through to the search screen
  }
  return null;
}

/** WMO weather code → display. Icon + text together, never color alone. */
function weatherInfo(code: number): { label: string; Icon: LucideIcon } {
  if (code === 0) return { label: "Clear", Icon: Sun };
  if (code <= 2) return { label: "Partly cloudy", Icon: CloudSun };
  if (code === 3) return { label: "Overcast", Icon: Cloud };
  if (code === 45 || code === 48) return { label: "Fog", Icon: CloudFog };
  if (code >= 51 && code <= 57) return { label: "Drizzle", Icon: CloudDrizzle };
  if ((code >= 61 && code <= 67) || (code >= 80 && code <= 82)) return { label: "Rain", Icon: CloudRain };
  if ((code >= 71 && code <= 77) || code === 85 || code === 86) return { label: "Snow", Icon: CloudSnow };
  if (code >= 95) return { label: "Thunderstorm", Icon: CloudLightning };
  return { label: "Cloudy", Icon: Cloud };
}

/**
 * Days are labeled by position — the API always returns today + 2 in the
 * *city's* timezone, so comparing against this machine's date could flip
 * "Today" around midnight for a city in another timezone.
 */
function dayLabel(index: number, day: DayForecast): string {
  if (index === 0) return "Today";
  if (index === 1) return "Tomorrow";
  const [y, m, d] = day.date.split("-").map(Number);
  return new Date(Date.UTC(y, m - 1, d)).toLocaleDateString(undefined, {
    weekday: "short",
    timeZone: "UTC",
  });
}

const deg = (n: number) => `${Math.round(n)}°`;

function geoLabel(r: GeoResult): string {
  return [r.name, r.admin1 !== r.name ? r.admin1 : undefined, r.country]
    .filter(Boolean)
    .join(", ");
}

export function WeatherWidget() {
  const [location, setLocation] = useState<GeoResult | null>(loadLocation);
  const [picking, setPicking] = useState(false);

  const choose = (r: GeoResult) => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(r));
    setLocation(r);
    setPicking(false);
  };

  if (!location || picking) {
    return (
      <LocationSearch
        onChoose={choose}
        onCancel={location ? () => setPicking(false) : undefined}
      />
    );
  }
  return <ForecastView location={location} onEdit={() => setPicking(true)} />;
}

function LocationSearch({
  onChoose,
  onCancel,
}: {
  onChoose: (r: GeoResult) => void;
  onCancel?: () => void;
}) {
  const [query, setQuery] = useState("");
  const [debounced, setDebounced] = useState("");
  useEffect(() => {
    const t = setTimeout(() => setDebounced(query), 300);
    return () => clearTimeout(t);
  }, [query]);
  const { data: results, isFetching } = useCitySearch(debounced);

  return (
    <div className="flex h-full flex-col gap-2">
      <div className="flex items-center gap-2">
        <Input
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Search for a city…"
          aria-label="Search for a city"
          autoFocus
        />
        {onCancel && (
          <Button variant="ghost" size="sm" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
      <div className="min-h-0 flex-1 overflow-auto">
        {(results ?? []).map((r) => (
          <button
            key={`${r.latitude},${r.longitude}`}
            type="button"
            onClick={() => onChoose(r)}
            className="flex w-full items-center gap-2 rounded-md px-2 py-1.5 text-left text-sm hover:bg-accent"
          >
            <MapPin className="size-3.5 shrink-0 text-muted-foreground" />
            <span className="truncate">{geoLabel(r)}</span>
          </button>
        ))}
        {debounced.trim().length >= 2 && !isFetching && results?.length === 0 && (
          <p className="py-4 text-center text-sm text-muted-foreground">
            No places found for “{debounced.trim()}”.
          </p>
        )}
        {debounced.trim().length < 2 && (
          <p className="py-4 text-center text-sm text-muted-foreground">
            Pick a city to see its 3-day forecast.
          </p>
        )}
      </div>
    </div>
  );
}

function ForecastView({
  location,
  onEdit,
}: {
  location: GeoResult;
  onEdit: () => void;
}) {
  const { data: forecast, isPending, isError, refetch } = useForecast(location);

  return (
    <div className="flex h-full flex-col gap-2">
      <div className="flex items-center gap-1.5">
        <MapPin className="size-3.5 shrink-0 text-muted-foreground" />
        <span className="truncate text-sm font-medium">{location.name}</span>
        <span className="truncate text-xs text-muted-foreground">{location.country}</span>
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label="Change location"
          className="ml-auto shrink-0"
          onClick={onEdit}
        >
          <Pencil className="size-3.5" />
        </Button>
      </div>

      {isError ? (
        <div className="flex flex-1 flex-col items-center justify-center gap-2">
          <p className="text-sm text-muted-foreground">Couldn’t load the forecast.</p>
          <Button variant="outline" size="sm" onClick={() => refetch()}>
            Try again
          </Button>
        </div>
      ) : isPending ? (
        <div className="grid flex-1 grid-cols-3 gap-2">
          {[0, 1, 2].map((i) => (
            <div key={i} className="animate-pulse rounded-md border bg-muted/40" />
          ))}
        </div>
      ) : (
        <div className="grid min-h-0 flex-1 grid-cols-3 gap-2">
          {forecast.days.map((day, i) => (
            <DayCard
              key={day.date}
              day={day}
              label={dayLabel(i, day)}
              currentTemp={i === 0 ? forecast.currentTemp : undefined}
            />
          ))}
        </div>
      )}
    </div>
  );
}

function DayCard({
  day,
  label,
  currentTemp,
}: {
  day: DayForecast;
  label: string;
  /** Set for today only: renders large and highlights the card. */
  currentTemp?: number;
}) {
  const { label: condition, Icon } = weatherInfo(day.weatherCode);
  const today = currentTemp !== undefined;

  return (
    <div
      className={`flex min-w-0 flex-col items-center justify-center gap-0.5 overflow-hidden rounded-md border p-1.5 text-center ${
        today ? "border-primary/40 bg-muted/50" : ""
      }`}
    >
      <span className="text-xs font-medium">{label}</span>
      <Icon className="size-6 text-muted-foreground" aria-hidden />
      <span className="w-full truncate text-xs text-muted-foreground" title={condition}>
        {condition}
      </span>
      {today && <span className="text-xl leading-tight font-semibold">{deg(currentTemp)}</span>}
      <span className="text-xs text-muted-foreground">
        {deg(day.tempMax)} / {deg(day.tempMin)}
      </span>
      {(day.precipProbability ?? 0) > 0 && (
        <span className="flex items-center gap-0.5 text-xs text-muted-foreground">
          <Droplets className="size-3" aria-hidden />
          {day.precipProbability}%
        </span>
      )}
    </div>
  );
}
