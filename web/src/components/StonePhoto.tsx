import { useEffect, useState } from "react";
import { api } from "../api/client";
import type { Stone } from "../api/types";
import { GemMark } from "./GemMark";

const cache = new Map<string, string>();

/** Loads a stone photo with the seller's login, and remembers it for instant re-display. */
export function StonePhoto({ stone, size = "md", onOpen }: {
  stone: Pick<Stone, "id" | "hasPhoto" | "gemHex" | "gemName" | "updatedAt">;
  size?: "sm" | "md" | "lg";
  onOpen?: (url: string) => void;
}) {
  const key = `${stone.id}:${stone.updatedAt}`;
  const [url, setUrl] = useState<string | undefined>(() => cache.get(key));

  useEffect(() => {
    if (!stone.hasPhoto) {
      setUrl(undefined);
      return;
    }
    const known = cache.get(key);
    if (known) {
      setUrl(known);
      return;
    }
    let alive = true;
    api.photo(stone.id)
      .then((blob) => {
        const objectUrl = URL.createObjectURL(blob);
        cache.set(key, objectUrl);
        if (alive) setUrl(objectUrl);
      })
      .catch(() => alive && setUrl(undefined));
    return () => {
      alive = false;
    };
  }, [key, stone.id, stone.hasPhoto]);

  return (
    <div className={`photo photo-${size}`}>
      {url ? (
        onOpen ? (
          <button type="button" className="photo-open" onClick={() => onOpen(url)} aria-label="Show photo larger">
            <img src={url} alt={`Photo of ${stone.gemName}`} />
          </button>
        ) : (
          <img src={url} alt={`Photo of ${stone.gemName}`} />
        )
      ) : (
        <GemMark hex={stone.gemHex} size={size === "sm" ? 34 : size === "md" ? 56 : 96} />
      )}
    </div>
  );
}
