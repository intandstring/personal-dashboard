import type { ComponentType } from "react";
import type { LucideIcon } from "lucide-react";
import { Dumbbell, Sparkles } from "lucide-react";
import { FitnessCalendarWidget } from "./FitnessCalendarWidget";
import { HelloWidget } from "./HelloWidget";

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
};

export function getWidgetDefinition(key: string): WidgetDefinition | undefined {
  return widgetRegistry[key];
}
