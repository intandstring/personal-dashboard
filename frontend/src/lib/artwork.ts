/**
 * CDN URLs for poster and cover art.
 *
 * The database stores an *id or path*, never a full URL — so the size is chosen
 * at render time and a list thumbnail doesn't download a dialog-sized image.
 * These two CDNs are also the one place the browser talks to a third party
 * directly rather than through our backend: no credential is involved in an
 * image request, and proxying binaries through Spring would buy nothing.
 */

/** TMDB poster from its stored relative path (e.g. "/abc.jpg"). */
export function tmdbPoster(path: string | null | undefined, size: "w92" | "w185"): string | null {
  return path ? `https://image.tmdb.org/t/p/${size}${path}` : null;
}

/** TMDB streaming-provider logo from its relative path; small is plenty. */
export function tmdbProviderLogo(path: string | null | undefined): string | null {
  return path ? `https://image.tmdb.org/t/p/w45${path}` : null;
}

/** IGDB cover from its stored image id. */
export function igdbCover(
  imageId: string | null | undefined,
  size: "t_cover_small" | "t_cover_big",
): string | null {
  return imageId ? `https://images.igdb.com/igdb/image/upload/${size}/${imageId}.jpg` : null;
}
