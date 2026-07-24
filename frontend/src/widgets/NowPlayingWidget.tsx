import { ImageOff, Plus } from "lucide-react";
import { gameToRequest, useGamePlatforms, useGames, useUpdateGame } from "@/api/games";
import { STATUS_PLAYING } from "@/api/types/games";
import { igdbCover } from "@/lib/artwork";
import { Button } from "@/components/ui/button";
import { lookupIcon } from "./lookupIcons";

export function NowPlayingWidget() {
  const { data: games, isLoading } = useGames(STATUS_PLAYING);
  const { data: platforms } = useGamePlatforms();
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
      {games.map((game) => {
        const cover = igdbCover(game.igdbCoverId, "t_cover_small");
        const platform = (platforms ?? []).find((p) => p.code === game.platform);
        const PlatformIcon = lookupIcon(platform?.icon);
        // A hand-typed game has no IGDB metadata, so the line falls back to
        // whatever it does have rather than rendering empty separators.
        const meta = [
          `${game.hoursPlayed}h played`,
          game.hoursToBeat ? `~${game.hoursToBeat}h to beat` : null,
          game.developer,
        ].filter(Boolean);

        return (
          <li
            key={game.id}
            className="flex items-center justify-between gap-2 rounded-lg border px-2 py-2"
          >
            {cover ? (
              <img
                src={cover}
                alt=""
                loading="lazy"
                className="h-12 w-9 shrink-0 rounded-sm object-cover"
              />
            ) : (
              <span className="flex h-12 w-9 shrink-0 items-center justify-center rounded-sm bg-muted">
                <ImageOff className="size-3.5 text-muted-foreground" />
              </span>
            )}

            <div className="min-w-0 flex-1">
              <p className="truncate text-sm font-medium">{game.title}</p>
              <p className="flex items-center gap-1 text-xs text-muted-foreground">
                {game.platform && (
                  <>
                    <PlatformIcon className="size-3.5 shrink-0" />
                    <span className="shrink-0">{platform?.label ?? game.platform} ·</span>
                  </>
                )}
                <span className="truncate">{meta.join(" · ")}</span>
              </p>
            </div>

            <Button
              variant="outline"
              size="sm"
              className="shrink-0"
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
        );
      })}
    </ul>
  );
}
