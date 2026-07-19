import { Plus } from "lucide-react";
import { gameToRequest, useGames, useUpdateGame } from "@/api/games";
import { GAME_PLATFORM_LABELS } from "@/api/types/games";
import { Button } from "@/components/ui/button";
import { platformIcon } from "./gamePlatformIcons";

export function NowPlayingWidget() {
  const { data: games, isLoading } = useGames("PLAYING");
  const updateGame = useUpdateGame();

  if (isLoading) {
    return <p className="text-sm text-muted-foreground">Loading…</p>;
  }

  if (!games || games.length === 0) {
    return (
      <p className="text-sm text-muted-foreground">
        Nothing in progress — mark a game as “Playing” in the library.
      </p>
    );
  }

  return (
    <ul className="flex flex-col gap-2">
      {games.map((game) => (
        <li
          key={game.id}
          className="flex items-center justify-between gap-2 rounded-lg border px-3 py-2"
        >
          <div className="min-w-0">
            <p className="truncate text-sm font-medium">{game.title}</p>
            <p className="flex items-center gap-1 text-xs text-muted-foreground">
              {game.platform && (
                <>
                  {(() => {
                    const Icon = platformIcon(game.platform);
                    return <Icon className="size-3.5 shrink-0" />;
                  })()}
                  <span>{GAME_PLATFORM_LABELS[game.platform]} ·</span>
                </>
              )}
              <span>{game.hoursPlayed}h played</span>
            </p>
          </div>
          <Button
            variant="outline"
            size="sm"
            title="Add one hour"
            disabled={updateGame.isPending}
            onClick={() =>
              updateGame.mutate({
                id: game.id,
                request: { ...gameToRequest(game), hoursPlayed: game.hoursPlayed + 1 },
              })
            }
          >
            <Plus className="size-3.5" />
            1h
          </Button>
        </li>
      ))}
    </ul>
  );
}
