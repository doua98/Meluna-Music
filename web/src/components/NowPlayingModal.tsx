import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  BookmarkPlus,
  ChevronDown,
  ExternalLink,
  Heart,
  ListMusic,
  ListPlus,
  Loader2,
  Moon,
  Music,
  Pause,
  Play,
  Repeat,
  Repeat1,
  Share2,
  Shuffle,
  SkipBack,
  SkipForward,
  SlidersHorizontal,
  X,
} from 'lucide-react';
import {
  AmbientPalette,
  LyricsData,
  OrbitStyle,
  PlayerVisualMode,
  RepeatMode,
  Track,
  formatDuration,
} from '../types';
import { AmbientBackdrop } from './AmbientBackdrop';
import { OrbitVisualizer } from './OrbitVisualizer';

interface Props {
  open: boolean;
  track: Track | null;
  palette: AmbientPalette;
  isPlaying: boolean;
  isBuffering: boolean;
  positionMs: number;
  durationMs: number;
  shuffle: boolean;
  repeat: RepeatMode;
  isFavorite: boolean;
  visualMode: PlayerVisualMode;
  orbitStyle: OrbitStyle;
  lyrics: LyricsData | null;
  lyricsLoading: boolean;
  loopA: number | null;
  loopB: number | null;
  sonicLabActive: boolean;
  speed: number;
  sleepRemainingSec: number | null;
  queue: Track[];
  onClose: () => void;
  onPlayPause: () => void;
  onPrev: () => void;
  onNext: () => void;
  onSeek: (ms: number) => void;
  onToggleShuffle: () => void;
  onCycleRepeat: () => void;
  onToggleFavorite: () => void;
  onAddToPlaylist: () => void;
  onVisualModeChange: (mode: PlayerVisualMode) => void;
  onToggleOrbitStyle: () => void;
  onSetLoopA: () => void;
  onSetLoopB: () => void;
  onClearLoop: () => void;
  onOpenSonicLab: () => void;
  onOpenFullSong: () => void;
  onSetSleepTimer: (minutes: number | null) => void;
  onBookmarkLyric: (text: string, timeMs: number) => void;
  onShareLyric: (text: string) => void;
  onSelectQueueTrack: (track: Track) => void;
}

const SLEEP_OPTIONS = [
  { label: 'Off', minutes: null },
  { label: '15 min', minutes: 15 },
  { label: '30 min', minutes: 30 },
  { label: '45 min', minutes: 45 },
  { label: '60 min', minutes: 60 },
];

export function NowPlayingModal({
  open,
  track,
  palette,
  isPlaying,
  isBuffering,
  positionMs,
  durationMs,
  shuffle,
  repeat,
  isFavorite,
  visualMode,
  orbitStyle,
  lyrics,
  lyricsLoading,
  loopA,
  loopB,
  sonicLabActive,
  speed,
  sleepRemainingSec,
  queue,
  onClose,
  onPlayPause,
  onPrev,
  onNext,
  onSeek,
  onToggleShuffle,
  onCycleRepeat,
  onToggleFavorite,
  onAddToPlaylist,
  onVisualModeChange,
  onToggleOrbitStyle,
  onSetLoopA,
  onSetLoopB,
  onClearLoop,
  onOpenSonicLab,
  onOpenFullSong,
  onSetSleepTimer,
  onBookmarkLyric,
  onShareLyric,
  onSelectQueueTrack,
}: Props) {
  const [showSleepMenu, setShowSleepMenu] = useState(false);
  const [showQueue, setShowQueue] = useState(false);
  const activeLineRef = useRef<HTMLDivElement | null>(null);

  const safeDuration = Math.max(1000, durationMs || track?.durationMs || 1000);
  const progress = Math.max(0, Math.min(1, positionMs / safeDuration));

  const activeLyricIndex = useMemo(() => {
    if (!lyrics || lyrics.lines.length === 0) return -1;
    if (!lyrics.isSynced) return 0;
    let idx = 0;
    for (let i = 0; i < lyrics.lines.length; i++) {
      if (positionMs + 200 >= lyrics.lines[i].timeMs) {
        idx = i;
      } else {
        break;
      }
    }
    return idx;
  }, [lyrics, positionMs]);

  useEffect(() => {
    if (open && visualMode === 'lyrics' && activeLineRef.current) {
      activeLineRef.current.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
  }, [open, visualMode, activeLyricIndex]);

  useEffect(() => {
    if (!open) {
      setShowSleepMenu(false);
      setShowQueue(false);
    }
  }, [open]);

  if (!open || !track) return null;

  const sourceMeta = track.isLocal
    ? { label: 'LOCAL AUDIO', color: '#38BDF8' }
    : !track.isPreviewOnly
      ? { label: track.source === 'archive' ? 'ARCHIVE · FULL' : 'FULL TRACK', color: '#34D399' }
      : { label: 'PREVIEW · 30s', color: '#F472B6' };

  const sleepLabel =
    sleepRemainingSec !== null
      ? `${Math.floor(sleepRemainingSec / 60)}:${(sleepRemainingSec % 60).toString().padStart(2, '0')}`
      : null;

  return (
    <div className="fixed inset-0 z-40 flex flex-col overflow-hidden bg-obsidian">
      <AmbientBackdrop palette={palette} intensity={1.45} />

      <div className="relative z-10 mx-auto flex h-full w-full max-w-2xl flex-col px-4 pb-6 pt-4 sm:px-6 sm:pt-6">
        {/* Top Bar */}
        <header className="flex items-center justify-between gap-2">
          <button
            onClick={onClose}
            aria-label="Close Now Playing"
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-white/10 text-pearl transition hover:bg-white/15"
          >
            <ChevronDown className="h-5 w-5" />
          </button>

          <div className="flex min-w-0 flex-col items-center gap-1">
            <span className="font-display text-[10px] font-semibold uppercase tracking-[0.22em] text-pearl/65">
              Now Playing
            </span>
            <div className="flex flex-wrap items-center justify-center gap-1.5">
              <span
                className="rounded-full px-2 py-0.5 font-display text-[9px] font-bold tracking-wider"
                style={{ backgroundColor: `${sourceMeta.color}28`, color: sourceMeta.color }}
              >
                {sourceMeta.label}
              </span>
              {track.isPreviewOnly && (
                <button
                  onClick={onOpenFullSong}
                  className="inline-flex items-center gap-1 rounded-full border border-pink-400/40 bg-pink-500/20 px-2 py-0.5 font-display text-[9px] font-bold tracking-wider text-pink-200 transition hover:bg-pink-500/30"
                >
                  OPEN FULL
                  <ExternalLink className="h-2.5 w-2.5" />
                </button>
              )}
            </div>
          </div>

          <div className="relative flex shrink-0 items-center gap-1.5">
            <button
              onClick={onOpenSonicLab}
              title="Sonic Lab"
              className="relative flex h-10 w-10 items-center justify-center rounded-full bg-white/10 text-pearl transition hover:bg-white/15"
            >
              <SlidersHorizontal className="h-4 w-4" />
              {sonicLabActive && (
                <span
                  className="absolute right-2 top-2 h-2 w-2 rounded-full"
                  style={{ backgroundColor: palette.secondary }}
                />
              )}
            </button>

            <button
              onClick={() => setShowSleepMenu((v) => !v)}
              title="Sleep timer"
              className="relative flex h-10 min-w-[40px] items-center justify-center gap-1 rounded-full bg-white/10 px-2.5 text-pearl transition hover:bg-white/15"
            >
              <Moon className="h-4 w-4" style={sleepLabel ? { color: palette.primary } : undefined} />
              {sleepLabel && (
                <span className="font-display text-[10px] font-semibold" style={{ color: palette.primary }}>
                  {sleepLabel}
                </span>
              )}
            </button>

            <button
              onClick={() => setShowQueue((v) => !v)}
              title="Up next queue"
              className="flex h-10 w-10 items-center justify-center rounded-full bg-white/10 text-pearl transition hover:bg-white/15"
              style={showQueue ? { backgroundColor: `${palette.primary}38`, color: palette.primary } : undefined}
            >
              <ListMusic className="h-4 w-4" />
            </button>

            {showSleepMenu && (
              <div className="glass-panel-strong absolute right-0 top-12 z-30 w-40 rounded-2xl p-1.5 shadow-2xl">
                <p className="px-2.5 py-1 font-display text-[10px] font-semibold uppercase tracking-wider text-slateMuted">
                  Sleep Timer
                </p>
                {SLEEP_OPTIONS.map((opt) => (
                  <button
                    key={opt.label}
                    onClick={() => {
                      onSetSleepTimer(opt.minutes);
                      setShowSleepMenu(false);
                    }}
                    className="flex w-full items-center justify-between rounded-xl px-2.5 py-2 text-left text-xs font-medium text-pearl transition hover:bg-white/10"
                  >
                    <span>{opt.label}</span>
                    {(opt.minutes === null && sleepRemainingSec === null) && (
                      <span className="h-1.5 w-1.5 rounded-full bg-emerald-400" />
                    )}
                  </button>
                ))}
              </div>
            )}
          </div>
        </header>

        {/* Mode Switcher */}
        <div className="mx-auto mt-4 flex rounded-full border border-white/15 bg-white/[0.06] p-1 backdrop-blur-md">
          {(['artwork', 'lyrics', 'orbit'] as PlayerVisualMode[]).map((mode) => {
            const active = visualMode === mode;
            const label = mode === 'artwork' ? 'Artwork' : mode === 'lyrics' ? 'Lyrics' : 'Orbit';
            return (
              <button
                key={mode}
                onClick={() => onVisualModeChange(mode)}
                className="rounded-full px-5 py-1.5 text-xs font-semibold transition"
                style={{
                  backgroundColor: active ? `${palette.primary}45` : 'transparent',
                  color: active ? '#F5F7FD' : '#A2ABC4',
                }}
              >
                {label}
              </button>
            );
          })}
        </div>

        {/* Center Stage */}
        <div className="relative my-4 flex min-h-0 flex-1 items-center justify-center">
          {visualMode === 'artwork' && (
            <div className="flex w-full flex-col items-center justify-center gap-4">
              <div
                className="relative aspect-square w-full max-w-[320px] overflow-hidden rounded-[2rem] border border-white/15 shadow-2xl transition-transform duration-500"
                style={{
                  transform: isPlaying ? 'scale(1)' : 'scale(0.95)',
                  boxShadow: `0 24px 80px -20px ${palette.primary}66`,
                }}
              >
                {track.artworkUrl ? (
                  <img src={track.artworkUrl} alt={track.title} className="h-full w-full object-cover" />
                ) : (
                  <div
                    className="flex h-full w-full items-center justify-center"
                    style={{ background: `linear-gradient(135deg, ${palette.primary}55, ${palette.secondary}44)` }}
                  >
                    <Music className="h-20 w-20 text-pearl/70" />
                  </div>
                )}
              </div>

              {track.isPreviewOnly && (
                <button
                  onClick={onOpenFullSong}
                  className="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-4 py-1.5 text-xs font-medium text-pearl/90 backdrop-blur-md transition hover:bg-white/15"
                >
                  <span>30s licensed preview · Open full song</span>
                  <ExternalLink className="h-3.5 w-3.5" style={{ color: palette.secondary }} />
                </button>
              )}
            </div>
          )}

          {visualMode === 'lyrics' && (
            <div className="glass-panel flex h-full max-h-[380px] w-full flex-col overflow-hidden rounded-3xl p-4 sm:p-5">
              {lyricsLoading ? (
                <div className="flex flex-1 flex-col items-center justify-center gap-2 text-slateMuted">
                  <Loader2 className="h-6 w-6 animate-spin" style={{ color: palette.primary }} />
                  <p className="text-xs">Finding synced lyrics…</p>
                </div>
              ) : !lyrics || lyrics.lines.length === 0 ? (
                <div className="flex flex-1 flex-col items-center justify-center gap-3 px-6 text-center">
                  <Music className="h-8 w-8 text-slateMuted/70" />
                  <p className="font-display text-sm font-semibold text-pearl">No lyrics found yet</p>
                  <p className="text-xs text-slateMuted">
                    Enjoy the instrumental — try adding Rain or Cosmic Drone inside Sonic Lab.
                  </p>
                  <button
                    onClick={onOpenSonicLab}
                    className="mt-1 rounded-full border border-white/15 bg-white/10 px-4 py-1.5 text-xs font-semibold text-pearl hover:bg-white/15"
                  >
                    Open Sonic Lab
                  </button>
                </div>
              ) : (
                <>
                  <div className="mb-2 flex items-center justify-between text-[11px] text-slateMuted">
                    <span className="font-display uppercase tracking-wider">
                      {lyrics.isSynced ? 'Synced · Tap a line to seek' : 'Lyrics'}
                    </span>
                    {lyrics.lines[activeLyricIndex] && (
                      <div className="flex items-center gap-1">
                        <button
                          onClick={() =>
                            onBookmarkLyric(
                              lyrics.lines[activeLyricIndex].text,
                              lyrics.isSynced ? lyrics.lines[activeLyricIndex].timeMs : positionMs
                            )
                          }
                          title="Save Lyric Moment"
                          className="flex h-7 items-center gap-1 rounded-full bg-white/10 px-2.5 text-[10px] font-semibold text-pearl hover:bg-white/15"
                        >
                          <BookmarkPlus className="h-3.5 w-3.5" style={{ color: palette.secondary }} />
                          Save
                        </button>
                        <button
                          onClick={() => onShareLyric(lyrics.lines[activeLyricIndex].text)}
                          title="Share line"
                          className="flex h-7 w-7 items-center justify-center rounded-full bg-white/10 text-pearl hover:bg-white/15"
                        >
                          <Share2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    )}
                  </div>

                  <div className="flex-1 space-y-3 overflow-y-auto px-1 py-10">
                    {lyrics.lines.map((line, idx) => {
                      const isActive = idx === activeLyricIndex;
                      return (
                        <div
                          key={`${line.timeMs}_${idx}`}
                          ref={isActive ? activeLineRef : null}
                          onClick={() => {
                            if (lyrics.isSynced) onSeek(line.timeMs);
                          }}
                          className={`group flex cursor-pointer items-center justify-between gap-3 rounded-2xl px-3 py-2 transition ${
                            isActive ? 'bg-white/10' : 'hover:bg-white/[0.04]'
                          }`}
                        >
                          <p
                            className={`transition-all duration-300 ${
                              isActive
                                ? 'font-display text-lg font-bold text-pearl sm:text-xl'
                                : 'text-sm font-medium text-pearl/45 sm:text-base'
                            }`}
                            style={
                              isActive
                                ? { textShadow: `0 0 24px ${palette.primary}88` }
                                : undefined
                            }
                          >
                            {line.text}
                          </p>
                          {isActive && (
                            <button
                              onClick={(e) => {
                                e.stopPropagation();
                                onBookmarkLyric(line.text, lyrics.isSynced ? line.timeMs : positionMs);
                              }}
                              aria-label="Save lyric moment"
                              className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-white/10 text-pearl/90 hover:bg-white/20"
                            >
                              <BookmarkPlus className="h-4 w-4" style={{ color: palette.primary }} />
                            </button>
                          )}
                        </div>
                      );
                    })}
                  </div>
                </>
              )}
            </div>
          )}

          {visualMode === 'orbit' && (
            <OrbitVisualizer
              track={track}
              palette={palette}
              isPlaying={isPlaying}
              progress={progress}
              orbitStyle={orbitStyle}
              speed={speed}
              onToggleStyle={onToggleOrbitStyle}
            />
          )}

          {/* Queue Slide-Over */}
          {showQueue && (
            <div className="glass-panel-strong absolute inset-0 z-20 flex flex-col overflow-hidden rounded-3xl p-4">
              <div className="mb-3 flex items-center justify-between">
                <h3 className="font-display text-sm font-bold text-pearl">
                  Up Next ({queue.length})
                </h3>
                <button
                  onClick={() => setShowQueue(false)}
                  aria-label="Close queue"
                  className="flex h-8 w-8 items-center justify-center rounded-full bg-white/10 text-pearl hover:bg-white/15"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>
              <div className="flex-1 space-y-1 overflow-y-auto">
                {queue.map((item) => {
                  const active = item.id === track.id;
                  return (
                    <button
                      key={item.id}
                      onClick={() => {
                        onSelectQueueTrack(item);
                        setShowQueue(false);
                      }}
                      className="flex w-full items-center gap-3 rounded-xl px-2.5 py-2 text-left transition hover:bg-white/10"
                      style={active ? { backgroundColor: `${palette.primary}25` } : undefined}
                    >
                      <div className="h-10 w-10 shrink-0 overflow-hidden rounded-lg bg-white/10">
                        {item.artworkUrl ? (
                          <img src={item.artworkUrl} alt={item.title} className="h-full w-full object-cover" />
                        ) : (
                          <div className="flex h-full w-full items-center justify-center">
                            <Music className="h-4 w-4 text-pearl/70" />
                          </div>
                        )}
                      </div>
                      <div className="min-w-0 flex-1">
                        <p
                          className="truncate text-xs font-semibold"
                          style={{ color: active ? palette.primary : '#F5F7FD' }}
                        >
                          {item.title}
                        </p>
                        <p className="truncate text-[11px] text-slateMuted">{item.artist}</p>
                      </div>
                      <span className="font-display text-[10px] text-slateMuted">
                        {formatDuration(item.durationMs)}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
          )}
        </div>

        {/* Track Title & Quick Actions */}
        <div className="flex items-center justify-between gap-3">
          <div className="min-w-0">
            <h2 className="truncate font-display text-2xl font-bold text-pearl">{track.title}</h2>
            <p className="truncate text-sm text-slateMuted">
              {track.artist}
              {track.album ? ` · ${track.album}` : ''}
            </p>
          </div>
          <div className="flex shrink-0 items-center gap-1">
            <button
              onClick={onToggleFavorite}
              aria-label="Favorite track"
              className="flex h-10 w-10 items-center justify-center rounded-full transition hover:bg-white/10"
            >
              <Heart
                className="h-5 w-5"
                style={{ color: isFavorite ? palette.tertiary : '#A2ABC4' }}
                fill={isFavorite ? palette.tertiary : 'none'}
              />
            </button>
            <button
              onClick={onAddToPlaylist}
              aria-label="Add to playlist"
              className="flex h-10 w-10 items-center justify-center rounded-full text-slateMuted transition hover:bg-white/10 hover:text-pearl"
            >
              <ListPlus className="h-5 w-5" />
            </button>
          </div>
        </div>

        {/* Seekbar + Timestamps */}
        <div className="mt-4">
          <div className="relative">
            {loopA !== null && loopB !== null && loopB > loopA && (
              <div
                className="pointer-events-none absolute top-1/2 h-1.5 -translate-y-1/2 rounded-full opacity-80"
                style={{
                  left: `${(loopA / safeDuration) * 100}%`,
                  width: `${Math.min(100, ((loopB - loopA) / safeDuration) * 100)}%`,
                  backgroundColor: palette.secondary,
                }}
              />
            )}
            <input
              type="range"
              min={0}
              max={safeDuration}
              step={200}
              value={Math.min(positionMs, safeDuration)}
              onChange={(e) => onSeek(Number(e.target.value))}
              className="gravity-slider relative z-10 w-full"
            />
          </div>
          <div className="mt-1.5 flex items-center justify-between font-display text-[11px] text-slateMuted">
            <span>{formatDuration(positionMs)}</span>
            <div className="flex items-center gap-1.5">
              <button
                onClick={onSetLoopA}
                className="rounded-full border px-2 py-0.5 text-[10px] font-semibold transition"
                style={{
                  borderColor: loopA !== null ? palette.secondary : 'rgba(255,255,255,0.14)',
                  backgroundColor: loopA !== null ? `${palette.secondary}28` : 'transparent',
                  color: loopA !== null ? palette.secondary : '#A2ABC4',
                }}
              >
                {loopA !== null ? `A ${formatDuration(loopA)}` : 'Loop A'}
              </button>
              <button
                onClick={onSetLoopB}
                className="rounded-full border px-2 py-0.5 text-[10px] font-semibold transition"
                style={{
                  borderColor: loopB !== null ? palette.primary : 'rgba(255,255,255,0.14)',
                  backgroundColor: loopB !== null ? `${palette.primary}28` : 'transparent',
                  color: loopB !== null ? palette.primary : '#A2ABC4',
                }}
              >
                {loopB !== null ? `B ${formatDuration(loopB)}` : 'Loop B'}
              </button>
              {(loopA !== null || loopB !== null) && (
                <button
                  onClick={onClearLoop}
                  className="rounded-full border border-white/15 bg-white/5 px-2 py-0.5 text-[10px] font-semibold text-pearl/80 hover:bg-white/10"
                >
                  Clear
                </button>
              )}
            </div>
            <span>{formatDuration(safeDuration)}</span>
          </div>
        </div>

        {/* Transport Controls */}
        <div className="mt-5 flex items-center justify-center gap-5 sm:gap-7">
          <button
            onClick={onToggleShuffle}
            aria-label="Toggle shuffle"
            className="flex h-10 w-10 items-center justify-center rounded-full transition hover:bg-white/10"
            style={{ color: shuffle ? palette.primary : '#A2ABC4' }}
          >
            <Shuffle className="h-5 w-5" />
          </button>

          <button
            onClick={onPrev}
            aria-label="Previous track"
            className="flex h-12 w-12 items-center justify-center rounded-full bg-white/[0.08] text-pearl transition hover:bg-white/15"
          >
            <SkipBack className="h-5 w-5 fill-current" />
          </button>

          <button
            onClick={onPlayPause}
            aria-label={isPlaying ? 'Pause' : 'Play'}
            className="flex h-16 w-16 items-center justify-center rounded-full text-obsidian shadow-2xl transition hover:scale-105 active:scale-95"
            style={{
              background: `linear-gradient(135deg, ${palette.primary}, ${palette.secondary})`,
              boxShadow: `0 12px 32px -8px ${palette.primary}99`,
            }}
          >
            {isBuffering ? (
              <Loader2 className="h-7 w-7 animate-spin" />
            ) : isPlaying ? (
              <Pause className="h-7 w-7 fill-current" />
            ) : (
              <Play className="ml-0.5 h-7 w-7 fill-current" />
            )}
          </button>

          <button
            onClick={onNext}
            aria-label="Next track"
            className="flex h-12 w-12 items-center justify-center rounded-full bg-white/[0.08] text-pearl transition hover:bg-white/15"
          >
            <SkipForward className="h-5 w-5 fill-current" />
          </button>

          <button
            onClick={onCycleRepeat}
            aria-label="Cycle repeat mode"
            className="flex h-10 w-10 items-center justify-center rounded-full transition hover:bg-white/10"
            style={{ color: repeat !== 'off' ? palette.primary : '#A2ABC4' }}
          >
            {repeat === 'one' ? <Repeat1 className="h-5 w-5" /> : <Repeat className="h-5 w-5" />}
          </button>
        </div>
      </div>
    </div>
  );
}
