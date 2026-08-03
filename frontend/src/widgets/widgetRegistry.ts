import type { ComponentType } from "react";
import type { LucideIcon } from "lucide-react";
import {
  CalendarClock,
  CalendarDays,
  Clapperboard,
  CloudSun,
  Dumbbell,
  Flame,
  Gamepad2,
  LineChart,
  Library,
  Link2,
  MonitorPlay,
  NotebookPen,
  Rocket,
  Sparkles,
  Target,
  TrendingUp,
  Wallet,
} from "lucide-react";
import { FitnessCalendarWidget } from "./FitnessCalendarWidget";
import { FitnessTrendWidget } from "./FitnessTrendWidget";
import { GameLibraryWidget } from "./GameLibraryWidget";
import { DiscoverWidget } from "./DiscoverWidget";
import { BudgetWidget } from "./BudgetWidget";
import { GoalDetailWidget } from "./GoalDetailWidget";
import { GoalsWidget } from "./GoalsWidget";
import { HelloWidget } from "./HelloWidget";
import { JournalWidget } from "./JournalWidget";
import { LinksWidget } from "./LinksWidget";
import { NowPlayingWidget } from "./NowPlayingWidget";
import { NowWatchingWidget } from "./NowWatchingWidget";
import { PlannerWidget } from "./PlannerWidget";
import { PlayingNextWidget } from "./PlayingNextWidget";
import { ScheduleWidget } from "./ScheduleWidget";
import { WatchlistWidget } from "./WatchlistWidget";
import { WeatherWidget } from "./WeatherWidget";

export interface WidgetDefinition {
  component: ComponentType;
  title: string;
  defaultSize: { w: number; h: number };
  icon: LucideIcon;
}

/**
 * Central widget registry: adding a widget to the dashboard means adding one
 * component file and one entry here. The key is the `widget_key` persisted by
 * the backend layout API.
 */
export const widgetRegistry: Record<string, WidgetDefinition> = {
  hello: {
    component: HelloWidget,
    title: "Hello",
    defaultSize: { w: 3, h: 2 },
    icon: Sparkles,
  },
  "fitness-calendar": {
    component: FitnessCalendarWidget,
    title: "Fitness Calendar",
    defaultSize: { w: 6, h: 5 },
    icon: Dumbbell,
  },
  "fitness-trend": {
    component: FitnessTrendWidget,
    title: "Exercise Trend",
    defaultSize: { w: 5, h: 4 },
    icon: TrendingUp,
  },
  "now-playing": {
    component: NowPlayingWidget,
    title: "Now Playing",
    defaultSize: { w: 3, h: 3 },
    icon: Gamepad2,
  },
  "now-watching": {
    component: NowWatchingWidget,
    title: "Now Watching",
    defaultSize: { w: 3, h: 3 },
    icon: MonitorPlay,
  },
  "game-library": {
    component: GameLibraryWidget,
    title: "Game Library",
    defaultSize: { w: 6, h: 4 },
    icon: Library,
  },
  goals: {
    component: GoalsWidget,
    title: "Goals",
    defaultSize: { w: 4, h: 4 },
    icon: Target,
  },
  budget: {
    component: BudgetWidget,
    title: "Budget",
    defaultSize: { w: 4, h: 5 },
    icon: Wallet,
  },
  journal: {
    component: JournalWidget,
    title: "Journal",
    defaultSize: { w: 4, h: 5 },
    icon: NotebookPen,
  },
  planner: {
    component: PlannerWidget,
    title: "Planner",
    defaultSize: { w: 6, h: 5 },
    icon: CalendarDays,
  },
  // Renamed from "today" — V20 carries existing placements to the new key.
  schedule: {
    component: ScheduleWidget,
    title: "Schedule",
    defaultSize: { w: 4, h: 5 },
    icon: CalendarClock,
  },
  weather: {
    component: WeatherWidget,
    title: "Weather",
    defaultSize: { w: 3, h: 3 },
    icon: CloudSun,
  },
  watchlist: {
    component: WatchlistWidget,
    title: "Watchlist",
    defaultSize: { w: 4, h: 5 },
    icon: Clapperboard,
  },
  discover: {
    component: DiscoverWidget,
    title: "Discover",
    defaultSize: { w: 4, h: 5 },
    icon: Flame,
  },
  "playing-next": {
    component: PlayingNextWidget,
    title: "Playing Next",
    defaultSize: { w: 4, h: 5 },
    icon: Rocket,
  },
  links: {
    component: LinksWidget,
    title: "Links",
    defaultSize: { w: 4, h: 4 },
    icon: Link2,
  },
  "goal-detail": {
    component: GoalDetailWidget,
    title: "Goal Trend",
    defaultSize: { w: 5, h: 4 },
    icon: LineChart,
  },
};

export function getWidgetDefinition(key: string): WidgetDefinition | undefined {
  return widgetRegistry[key];
}
