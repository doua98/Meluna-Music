import { ExternalLink, Music, PlayCircle, Radio, Search, X } from 'lucide-react';
import { AmbientPalette, Track } from '../types';

interface Props {
  track: Track | null;
  palette: AmbientPalette;
  onClose: () => void;
  onFindOpenVersions: (title: string) => void;
}

export function FullSongModal({ track, palette, onClose, onFindOpenVersions }: Props) {
  if (!track) return null;
  const q = encodeURIComponent(`${track.title} ${track.artist}`);

  const links = [
    {
      label: 'YouTube Music',
      subtitle: 'Play full song & official audio',
      href: `https://music.youtube.com/search?q=${q}`,
      accent: '#FF4E45',
      icon: <PlayCircle className="h-5 w-5" />,
    },
    {
      label: 'YouTube',
      subtitle: 'Official video, OST & live versions',
      href: `https://www.youtube.com/results?search_query=${q}`,
      accent: '#FF6B6B',
      icon: <PlayCircle className="h-5 w-5" />,
    },
    {
      label: 'Spotify',
      subtitle: 'Stream full track on Spotify',
      href: `https://open.spotify.com/search/${q}`,
      accent: '#1DB954',
      icon: <Radio className="h-5 w-5" />,
    },
    {
      label: 'Apple Music',
      subtitle: 'Open full track & album',
      href: `https://music.apple.com/search?term=${q}`,
      accent: '#FA586A',
      icon: <Music className="h-5 w-5" />,
    },
  ];

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/65 p-0 backdrop-blur-sm sm:items-center sm:p-4">
      <div className="glass-panel-strong w-full max-w-md rounded-t-3xl p-5 sm:rounded-3xl">
        <div className="mb-4 flex items-center justify-between gap-3">
          <div className="flex min-w-0 items-center gap-3">
            <div className="h-12 w-12 shrink-0 overflow-hidden rounded-xl bg-white/10">
              {track.artworkUrl ? (
                <img src={track.artworkUrl} alt={track.title} className="h-full w-full object-cover" />
              ) : (
                <div className="flex h-full w-full items-center justify-center">
                  <Music className="h-5 w-5 text-pearl/75" />
                </div>
              )}
            </div>
            <div className="min-w-0">
              <h2 className="font-display text-lg font-bold text-pearl">Open Full Song</h2>
              <p className="truncate text-xs text-slateMuted">
                {track.title} · {track.artist}
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            aria-label="Close"
            className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-white/10 text-pearl hover:bg-white/15"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <p className="mb-4 text-xs leading-relaxed text-slateMuted">
          Major-label releases and movie scores play as 30s previews here. Jump straight to the full
          song on your service — or search open full-length versions inside Gravity Music.
        </p>

        <div className="space-y-2.5">
          {links.map((item) => (
            <a
              key={item.label}
              href={item.href}
              target="_blank"
              rel="noopener noreferrer"
              onClick={onClose}
              className="flex items-center gap-3 rounded-2xl border border-white/10 bg-white/5 px-3.5 py-3 transition hover:bg-white/10"
            >
              <span
                className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full"
                style={{ backgroundColor: `${item.accent}28`, color: item.accent }}
              >
                {item.icon}
              </span>
              <span className="min-w-0 flex-1">
                <span className="block text-sm font-semibold text-pearl">{item.label}</span>
                <span className="block truncate text-xs text-slateMuted">{item.subtitle}</span>
              </span>
              <ExternalLink className="h-4 w-4 text-slateMuted" />
            </a>
          ))}

          <button
            onClick={() => {
              onFindOpenVersions(track.title);
              onClose();
            }}
            className="flex w-full items-center gap-3 rounded-2xl border border-white/10 bg-white/5 px-3.5 py-3 text-left transition hover:bg-white/10"
          >
            <span
              className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full"
              style={{ backgroundColor: `${palette.secondary}28`, color: palette.secondary }}
            >
              <Search className="h-4 w-4" />
            </span>
            <span className="min-w-0 flex-1">
              <span className="block text-sm font-semibold text-pearl">Find Open Full-Length Versions</span>
              <span className="block truncate text-xs text-slateMuted">
                Search Audius &amp; Internet Archive right here
              </span>
            </span>
          </button>
        </div>
      </div>
    </div>
  );
}
