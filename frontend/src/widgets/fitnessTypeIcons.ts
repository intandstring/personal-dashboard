import {
  Activity,
  Bike,
  Dumbbell,
  Flower2,
  Footprints,
  Mountain,
  PersonStanding,
  Waves,
  type LucideIcon,
} from "lucide-react";

const TYPE_ICONS: Record<string, LucideIcon> = {
  run: Footprints,
  walk: PersonStanding,
  lift: Dumbbell,
  bike: Bike,
  swim: Waves,
  yoga: Flower2,
  climb: Mountain,
  other: Activity,
};

export function typeIcon(type: string): LucideIcon {
  return TYPE_ICONS[type] ?? Activity;
}
