import { ExternalLink, Heart, ListPlus, Music, Trash2 } from 'lucide-react';
import { AmbientPalette, Track, formatDuration } from '../types';

interface Props {
  track: Track;
  palette: AmbientPalette;
  isCurrent: boolean;
  isPlaying: boolean;
  isFavorite: boolean;
  onPlay: () => void;
  onToggleFavorite: () => void;
  onAddToPlaylist: () => void;
  onOpenFullSong?: () => void;
  onRemove?: () => void;
}

export function TrackRow({
  track,
  palette,
  isCurrent,
  isPlaying,
  isFavorite,
  onPlay,
  onToggleFavorite,
  onAddToPlaylist,
  onOpenFullSong,
  onRemove,
}: Props) {
  return (
    <div
      onClick={onPlay}
      className="group flex cursor-pointer items-center gap-3 rounded-2xl px-2.5 py-2 transition hover:bg-white/[0.06]"
      style={isCurrent ? { backgroundColor: `${palette.primary}20` } : undefined}
    >
      <div className="relative h-12 w-12 shrink-0 overflow-hidden rounded-xl bg-white/10">
        {track.artworkUrl ? (
          <img src={track.artworkUrl} alt={track.title} className="h-full w-full object-cover" />
        ) : (
          <div className="flex h-full w-full items-center justify-center">
            <Music className="h-5 w-5 text-pearl/70" />
          </div>
        )}
        {isCurrent && (
          <div className="absolute inset-0 flex items-center justify-center bg-black/45">
            <div className="flex h-4 items-end gap-[2.5px]">
              <span className={`w-[3px] rounded-full bg-pearl ${isPlaying ? 'eq-bar-1' : 'h-1.5'}`} />
              <span className={`w-[3px] rounded-full bg-pearl ${isPlaying ? 'eq-bar-2' : 'h-2.5'}`} />
              <span className={`w-[3px] rounded-full bg-pearl ${isPlaying ? 'eq-bar-3' : 'h-1.5'}`} />
            </div>
          </div>
        )}
      </div>

      <div className="min-w-0 flex-1">
        <p
          className="truncate text-sm font-semibold"
          style={{ color: isCurrent ? palette.primary : '#F5F7FD' }}
        >
          {track.title}
        </p>
        <div className="mt-0.5 flex items-center gap-1.5 text-xs text-slateMuted">
          {track.isLocal ? (
            <Badge label="LOCAL" color="#38BDF8" />
          ) : !track.isPreviewOnly ? (
            <Badge label={track.source === 'archive' ? 'ARCHIVE' : 'FULL'} color="#34D399" />
          ) : (
            <Badge label="PREVIEW" color="#F472B6" />
          )}
          {track.isSoundtrack && <Badge label="OST" color="#A78BFA" />}
          <span className="truncate">
            {track.artist} · {formatDuration(track.durationMs)}
          </span>
        </div>
        {track.matchedLyricSnippet && (
          <p className="mt-0.5 truncate text-[11px] italic" style={{ color: palette.primary }}>
            “{track.matchedLyricSnippet}”
          </p>
        )}
      </div>

      <div className="flex shrink-0 items-center gap-0.5" onClick={(e) => e.stopPropagation()}>
        {track.isPreviewOnly && onOpenFullSong && (
          <button
            onClick={onOpenFullSong}
            title="Open Full Song"
            className="flex h-9 w-9 items-center justify-center rounded-full text-pink-300/80 transition hover:bg-white/10 hover:text-pearl"
          >
            <ExternalLink className="h-4 w-4" />
          </button>
        )}
        <button
          onClick={onToggleFavorite}
          aria-label="Toggle favorite"
          className="flex h-9 w-9 items-center justify-center rounded-full transition hover:bg-white/10"
        >
          <Heart
            className="h-4 w-4"
            style={{ color: isFavorite ? palette.tertiary : '#A2ABC4' }}
            fill={isFavorite ? palette.tertiary : 'none'}
          />
        </button>
        <button
          onClick={onAddToPlaylist}
          aria-label="Add to playlist"
          className="flex h-9 w-9 items-center justify-center rounded-full text-slateMuted transition hover:bg-white/10 hover:text-pearl"
        >
          <ListPlus className="h-4 w-4" />
        </button>
        {onRemove && (
          <button
            onClick={onRemove}
            aria-label="Remove track"
            className="flex h-9 w-9 items-center justify-center rounded-full text-slateMuted transition hover:bg-white/10 hover:text-rose-400"
          >
            <Trash2 className="h-4 w-4" />
          </button>
        )}
      </div>
    </div>
  );
}

function Badge({ label, color }: { label: string; color: string }) {
  return (
    <span
      className="shrink-0 rounded px-1.5 py-[1px] font-display text-[9px] font-bold tracking-wider"
      style={{ backgroundColor: `${color}28`, color }}
    >
      {label}
    </span>
  );
}
