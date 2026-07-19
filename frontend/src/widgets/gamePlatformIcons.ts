import {
  Gamepad,
  Gamepad2,
  GamepadDirectional,
  Glasses,
  Monitor,
  type LucideIcon,
} from "lucide-react";
import type { GamePlatform } from "@/api/types/games";

const PLATFORM_ICONS: Record<GamePlatform, LucideIcon> = {
  SWITCH_2: GamepadDirectional,
  PC: Monitor,
  PS5: Gamepad2,
  XBOX: Gamepad,
  QUEST_3: Glasses,
};

export function platformIcon(platform: GamePlatform): LucideIcon {
  return PLATFORM_ICONS[platform];
}
