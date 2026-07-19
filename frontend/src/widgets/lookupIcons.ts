import {
  Activity,
  Bike,
  Dumbbell,
  Flower2,
  Footprints,
  Gamepad,
  Gamepad2,
  GamepadDirectional,
  Glasses,
  Monitor,
  Mountain,
  PersonStanding,
  Waves,
  type LucideIcon,
} from "lucide-react";

/**
 * Maps the `icon` name stored in a lookup table row to a component.
 *
 * The database owns which values exist and which icon each one uses; this file
 * only resolves those names, because icons are React components and importing
 * all of lucide would balloon the bundle. Adding a lookup row with a new icon
 * name means adding one line here.
 */
const ICONS: Record<string, LucideIcon> = {
  activity: Activity,
  bike: Bike,
  dumbbell: Dumbbell,
  footprints: Footprints,
  "flower-2": Flower2,
  gamepad: Gamepad,
  "gamepad-2": Gamepad2,
  "gamepad-directional": GamepadDirectional,
  glasses: Glasses,
  monitor: Monitor,
  mountain: Mountain,
  "person-standing": PersonStanding,
  waves: Waves,
};

/** Falls back to a generic icon so an unmapped name never breaks a widget. */
export function lookupIcon(name: string | undefined): LucideIcon {
  return (name && ICONS[name]) || Activity;
}
