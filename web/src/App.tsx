import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  Bookmark,
  Compass,
  ExternalLink,
  FolderPlus,
  HardDrive,
  Heart,
  Home,
  Library,
  Loader2,
  Music,
  Pause,
  Play,
  Plus,
  Search,
  Share2,
  ShieldCheck,
  SkipBack,
  SkipForward,
  SlidersHorizontal,
  Sparkles,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import {
  AmbientPalette,
  AppTab,
  CURATED_MOODS,
  CollectionSort,
  DEFAULT_PALETTE,
  EQ_PRESETS,
  EqPreset,
  LyricMoment,
  LyricsData,
  MoodMix,
  OrbitStyle,
  PlayHistoryEntry,
  PlayerVisualMode,
  Playlist,
  QUICK_SEARCHES,
  RepeatMode,
  SearchFilter,
  SoundscapeState,
  Track,
  VibePreset,
  formatDuration,
} from './types';
import { audioEngine } from './services/audioEngine';
import { extractAmbientPalette } from './services/colorExtractor';
import { fetchTrackLyrics, loadMoodTracks, searchUnified } from './services/musicApi';
import { Storage } from './services/storage';
import { AmbientBackdrop } from './components/AmbientBackdrop';
import { FullSongModal } from './components/FullSongModal';
import { NowPlayingModal } from './components/NowPlayingModal';
import { SonicLabModal } from './components/SonicLabModal';
import { TrackRow } from './components/TrackRow';

type LibrarySection = 'overview' | 'favorites' | 'local' | { playlistId: string };

const EMPTY_SOUNDSCAPE: SoundscapeState = { rain: 0, vinyl: 0, drone: 0, breeze: 0 };

function getGreeting(): string {
  const hour = new Date().getHours();
  if (hour < 12) return 'Good morning';
  if (hour < 18) return 'Good afternoon';
  return 'Good evening';
}

function sortTracks(list: Track[], sort: CollectionSort): Track[] {
  const copy = [...list];
  if (sort === 'title') return copy.sort((a, b) => a.title.localeCompare(b.title));
  if (sort === 'artist') return copy.sort((a, b) => a.artist.localeCompare(b.artist));
  if (sort === 'longest') return copy.sort((a, b) => b.durationMs - a.durationMs);
  return copy;
}

export default function App() {
  // Navigation
  const [tab, setTab] = useState<AppTab>('home');
  const [librarySection, setLibrarySection] = useState<LibrarySection>('overview');

  // Persisted collections
  const [favorites, setFavorites] = useState<Track[]>(() => Storage.loadFavorites());
  const [playlists, setPlaylists] = useState<Playlist[]>(() => Storage.loadPlaylists());
  const [moments, setMoments] = useState<LyricMoment[]>(() => Storage.loadMoments());
  const [history, setHistory] = useState<PlayHistoryEntry[]>(() => Storage.loadHistory());
  const [localTracks, setLocalTracks] = useState<Track[]>([]);

  // Home catalog
  const [selectedMood, setSelectedMood] = useState<MoodMix>(CURATED_MOODS[0]);
  const [moodTracks, setMoodTracks] = useState<Track[]>([]);
  const [moodLoading, setMoodLoading] = useState<boolean>(true);
  const [recentTracks, setRecentTracks] = useState<Track[]>([]);

  // Search
  const [searchQuery, setSearchQuery] = useState('');
  const [searchFilter, setSearchFilter] = useState<SearchFilter>('all');
  const [hidePreviews, setHidePreviews] = useState(false);
  const [searchResults, setSearchResults] = useState<Track[]>([]);
  const [searchLoading, setSearchLoading] = useState(false);
  const [hasSearched, setHasSearched] = useState(false);

  // Playback
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const corsRetryRef = useRef<string | null>(null);
  const [queue, setQueue] = useState<Track[]>([]);
  const [currentTrack, setCurrentTrack] = useState<Track | null>(null);
  const [isPlaying, setIsPlaying] = useState(false);
  const [isBuffering, setIsBuffering] = useState(false);
  const [positionMs, setPositionMs] = useState(0);
  const [durationMs, setDurationMs] = useState(0);
  const [shuffle, setShuffle] = useState(false);
  const [repeat, setRepeat] = useState<RepeatMode>('off');
  const [loopA, setLoopA] = useState<number | null>(null);
  const [loopB, setLoopB] = useState<number | null>(null);
  const [sleepRemainingSec, setSleepRemainingSec] = useState<number | null>(null);
  const [useCorsAudio, setUseCorsAudio] = useState(true);

  // Aesthetics & Visualizers
  const [palette, setPalette] = useState<AmbientPalette>(DEFAULT_PALETTE);
  const [nowPlayingOpen, setNowPlayingOpen] = useState(false);
  const [visualMode, setVisualMode] = useState<PlayerVisualMode>('artwork');
  const [orbitStyle, setOrbitStyle] = useState<OrbitStyle>('rings');
  const [lyrics, setLyrics] = useState<LyricsData | null>(null);
  const [lyricsLoading, setLyricsLoading] = useState(false);

  // Sonic Lab
  const [sonicLabOpen, setSonicLabOpen] = useState(false);
  const [soundscape, setSoundscape] = useState<SoundscapeState>(EMPTY_SOUNDSCAPE);
  const [speed, setSpeed] = useState(1.0);
  const [preservesPitch, setPreservesPitch] = useState(true);
  const [activeVibeId, setActiveVibeId] = useState('original');
  const [eqGains, setEqGains] = useState<number[]>([0, 0, 0, 0, 0]);
  const [bassBoost, setBassBoost] = useState(0);
  const [activeEqPresetId, setActiveEqPresetId] = useState('flat');

  // Modals & Library controls
  const [fullSongTrack, setFullSongTrack] = useState<Track | null>(null);
  const [playlistModalTrack, setPlaylistModalTrack] = useState<Track | null>(null);
  const [createPlaylistOpen, setCreatePlaylistOpen] = useState(false);
  const [newPlaylistName, setNewPlaylistName] = useState('');
  const [collectionQuery, setCollectionQuery] = useState('');
  const [collectionSort, setCollectionSort] = useState<CollectionSort>('newest');
  const [toast, setToast] = useState<string | null>(null);

  const showToast = useCallback((msg: string) => {
    setToast(msg);
  }, []);

  useEffect(() => {
    if (!toast) return;
    const t = window.setTimeout(() => setToast(null), 2600);
    return () => window.clearTimeout(t);
  }, [toast]);

  // Persist localStorage
  useEffect(() => Storage.saveFavorites(favorites), [favorites]);
  useEffect(() => Storage.savePlaylists(playlists), [playlists]);
  useEffect(() => Storage.saveMoments(moments), [moments]);
  useEffect(() => Storage.saveHistory(history), [history]);

  // Load curated mood tracks
  useEffect(() => {
    let active = true;
    setMoodLoading(true);
    loadMoodTracks(selectedMood)
      .then((tracks) => {
        if (!active) return;
        setMoodTracks(tracks);
        if (queue.length === 0 && tracks.length > 0) setQueue(tracks);
      })
      .finally(() => {
        if (active) setMoodLoading(false);
      });
    return () => {
      active = false;
    };
  }, [selectedMood]); // eslint-disable-line react-hooks/exhaustive-deps

  // Debounced unified search
  useEffect(() => {
    const clean = searchQuery.trim();
    if (!clean) {
      setSearchResults([]);
      setHasSearched(false);
      setSearchLoading(false);
      return;
    }
    let active = true;
    setSearchLoading(true);
    const timer = window.setTimeout(() => {
      searchUnified(clean, searchFilter, hidePreviews)
        .then((res) => {
          if (!active) return;
          setSearchResults(res);
          setHasSearched(true);
        })
        .finally(() => {
          if (active) setSearchLoading(false);
        });
    }, 340);
    return () => {
      active = false;
      window.clearTimeout(timer);
    };
  }, [searchQuery, searchFilter, hidePreviews]);

  // Dynamic ambient palette & lyrics when track changes
  useEffect(() => {
    if (!currentTrack) {
      setPalette(DEFAULT_PALETTE);
      setLyrics(null);
      return;
    }
    let active = true;
    extractAmbientPalette(currentTrack).then((p) => {
      if (active) setPalette(p);
    });
    setLyricsLoading(true);
    setLyrics(null);
    fetchTrackLyrics(currentTrack)
      .then((l) => {
        if (active) setLyrics(l);
      })
      .finally(() => {
        if (active) setLyricsLoading(false);
      });
    return () => {
      active = false;
    };
  }, [currentTrack?.id]); // eslint-disable-line react-hooks/exhaustive-deps

  // Sync audio playback parameters
  useEffect(() => {
    const audio = audioRef.current;
    if (!audio) return;
    audio.playbackRate = speed;
    const extended = audio as HTMLAudioElement & {
      preservesPitch?: boolean;
      mozPreservesPitch?: boolean;
      webkitPreservesPitch?: boolean;
    };
    extended.preservesPitch = preservesPitch;
    extended.mozPreservesPitch = preservesPitch;
    extended.webkitPreservesPitch = preservesPitch;
  }, [speed, preservesPitch, currentTrack?.id]);

  // Sync EQ and Soundscapes
  useEffect(() => {
    audioEngine.setEq(eqGains, bassBoost);
  }, [eqGains, bassBoost]);

  useEffect(() => {
    audioEngine.updateSoundscape(soundscape);
  }, [soundscape]);

  // Sleep timer countdown
  useEffect(() => {
    if (sleepRemainingSec === null) return;
    if (sleepRemainingSec <= 0) {
      audioRef.current?.pause();
      setIsPlaying(false);
      setSleepRemainingSec(null);
      showToast('Sleep timer ended — playback paused');
      return;
    }
    const id = window.setInterval(() => {
      setSleepRemainingSec((prev) => (prev === null ? null : prev - 1));
    }, 1000);
    return () => window.clearInterval(id);
  }, [sleepRemainingSec, showToast]);

  // Escape key closes modals
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        if (fullSongTrack) setFullSongTrack(null);
        else if (playlistModalTrack) setPlaylistModalTrack(null);
        else if (createPlaylistOpen) setCreatePlaylistOpen(false);
        else if (sonicLabOpen) setSonicLabOpen(false);
        else if (nowPlayingOpen) setNowPlayingOpen(false);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [fullSongTrack, playlistModalTrack, createPlaylistOpen, sonicLabOpen, nowPlayingOpen]);

  const favoriteIds = useMemo(() => new Set(favorites.map((t) => t.id)), [favorites]);

  const sonicLabActive = useMemo(
    () =>
      soundscape.rain > 0.01 ||
      soundscape.vinyl > 0.01 ||
      soundscape.drone > 0.01 ||
      soundscape.breeze > 0.01 ||
      Math.abs(speed - 1.0) > 0.01 ||
      bassBoost > 0.02 ||
      eqGains.some((g) => Math.abs(g) > 0.02),
    [soundscape, speed, bassBoost, eqGains]
  );

  const playTrack = useCallback(
    (track: Track, list?: Track[], seekToMs?: number) => {
      if (list && list.length > 0) setQueue(list);
      else if (queue.length === 0) setQueue([track]);

      setLoopA(null);
      setLoopB(null);
      setUseCorsAudio(true);
      corsRetryRef.current = null;
      setCurrentTrack(track);
      setPositionMs(seekToMs ?? 0);
      setDurationMs(track.durationMs);
      setIsBuffering(true);

      setRecentTracks((prev) => [track, ...prev.filter((x) => x.id !== track.id)].slice(0, 12));
      setHistory((prev) => [
        {
          trackId: track.id,
          title: track.title,
          artist: track.artist,
          genre: track.genre,
          durationMs: track.durationMs,
          playedAt: Date.now(),
        },
        ...prev,
      ]);

      const audio = audioRef.current;
      if (audio) {
        audioEngine.connectMediaElement(audio);
        audio.src = track.audioUri;
        audio.currentTime = (seekToMs ?? 0) / 1000;
        audio
          .play()
          .then(() => {
            setIsPlaying(true);
            setIsBuffering(false);
          })
          .catch(() => {
            setIsBuffering(false);
            setIsPlaying(false);
          });
      }
    },
    [queue.length]
  );

  const handlePlayPause = useCallback(() => {
    const audio = audioRef.current;
    if (!audio || !currentTrack) {
      if (moodTracks.length > 0) playTrack(moodTracks[0], moodTracks);
      return;
    }
    audioEngine.connectMediaElement(audio);
    if (audio.paused) {
      audio
        .play()
        .then(() => setIsPlaying(true))
        .catch(() => showToast('Tap again to start playback'));
    } else {
      audio.pause();
      setIsPlaying(false);
    }
  }, [currentTrack, moodTracks, playTrack, showToast]);

  const handleNext = useCallback(() => {
    const list = queue.length > 0 ? queue : moodTracks;
    if (list.length === 0) return;
    if (shuffle && list.length > 1) {
      const candidates = list.filter((t) => t.id !== currentTrack?.id);
      playTrack(candidates[Math.floor(Math.random() * candidates.length)], list);
      return;
    }
    const idx = list.findIndex((t) => t.id === currentTrack?.id);
    const nextIdx = (idx + 1) % list.length;
    playTrack(list[nextIdx], list);
  }, [queue, moodTracks, shuffle, currentTrack?.id, playTrack]);

  const handlePrev = useCallback(() => {
    if (positionMs > 4000 && audioRef.current) {
      audioRef.current.currentTime = 0;
      setPositionMs(0);
      return;
    }
    const list = queue.length > 0 ? queue : moodTracks;
    if (list.length === 0) return;
    const idx = list.findIndex((t) => t.id === currentTrack?.id);
    const prevIdx = idx <= 0 ? list.length - 1 : idx - 1;
    playTrack(list[prevIdx], list);
  }, [positionMs, queue, moodTracks, currentTrack?.id, playTrack]);

  const handleSeek = useCallback((ms: number) => {
    const audio = audioRef.current;
    if (audio) audio.currentTime = Math.max(0, ms / 1000);
    setPositionMs(Math.max(0, ms));
  }, []);

  const toggleFavorite = useCallback(
    (track: Track) => {
      setFavorites((prev) => {
        const exists = prev.some((t) => t.id === track.id);
        showToast(exists ? 'Removed from Liked Songs' : 'Saved to Liked Songs');
        return exists ? prev.filter((t) => t.id !== track.id) : [track, ...prev];
      });
    },
    [showToast]
  );

  const handleCreatePlaylist = (name: string, trackToAdd?: Track | null) => {
    const clean = name.trim();
    if (!clean) return;
    const created: Playlist = {
      id: `pl_${Date.now()}`,
      name: clean,
      description: 'Created locally in Gravity Music',
      createdAt: Date.now(),
      tracks: trackToAdd ? [trackToAdd] : [],
    };
    setPlaylists((prev) => [created, ...prev]);
    setNewPlaylistName('');
    setCreatePlaylistOpen(false);
    setPlaylistModalTrack(null);
    showToast(trackToAdd ? `Added to “${clean}”` : `Created playlist “${clean}”`);
  };

  const addTrackToPlaylist = (playlistId: string, track: Track) => {
    setPlaylists((prev) =>
      prev.map((pl) => {
        if (pl.id !== playlistId) return pl;
        if (pl.tracks.some((t) => t.id === track.id)) return pl;
        return { ...pl, tracks: [track, ...pl.tracks] };
      })
    );
    const name = playlists.find((p) => p.id === playlistId)?.name || 'playlist';
    setPlaylistModalTrack(null);
    showToast(`Added to “${name}”`);
  };

  const removeTrackFromPlaylist = (playlistId: string, trackId: string) => {
    setPlaylists((prev) =>
      prev.map((pl) => (pl.id === playlistId ? { ...pl, tracks: pl.tracks.filter((t) => t.id !== trackId) } : pl))
    );
    showToast('Removed from playlist');
  };

  const deletePlaylist = (playlistId: string) => {
    setPlaylists((prev) => prev.filter((p) => p.id !== playlistId));
    setLibrarySection('overview');
    showToast('Playlist deleted');
  };

  const handleImportFiles = (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []);
    if (files.length === 0) return;
    const imported: Track[] = files.map((file, idx) => {
      const url = URL.createObjectURL(file);
      const cleanName = file.name.replace(/\.[^.]+$/, '').replace(/[_]+/g, ' ');
      return {
        id: `local_${Date.now()}_${idx}_${file.name}`,
        title: cleanName,
        artist: 'Local Device Audio',
        album: 'Imported File',
        artworkUrl: null,
        audioUri: url,
        durationMs: 180_000,
        genre: 'Local',
        isLocal: true,
        isPreviewOnly: false,
        isSoundtrack: false,
        source: 'local',
      };
    });
    setLocalTracks((prev) => [...imported, ...prev]);
    showToast(`Imported ${imported.length} local track${imported.length > 1 ? 's' : ''}`);
    if (!currentTrack && imported[0]) playTrack(imported[0], [...imported, ...localTracks]);
    e.target.value = '';
  };

  const handleBookmarkLyric = (text: string, timeMs: number) => {
    if (!currentTrack) return;
    const moment: LyricMoment = {
      id: `lm_${Date.now()}`,
      track: currentTrack,
      lyricText: text,
      timestampMs: timeMs,
      savedAt: Date.now(),
    };
    setMoments((prev) => [moment, ...prev].slice(0, 60));
    showToast('Saved Lyric Moment');
  };

  const handleShareLyric = async (text: string, track = currentTrack) => {
    const quote = track ? `“${text}” — ${track.title} · ${track.artist}` : `“${text}”`;
    try {
      if (navigator.share) {
        await navigator.share({ title: 'Gravity Music Lyric Moment', text: quote });
      } else {
        await navigator.clipboard.writeText(quote);
        showToast('Copied lyric quote to clipboard');
      }
    } catch {
      // User cancelled share dialog
    }
  };

  const tasteSummary = useMemo(() => {
    if (history.length === 0) return null;
    const genreCounts = new Map<string, number>();
    const artistCounts = new Map<string, number>();
    let totalMs = 0;
    for (const h of history) {
      totalMs += h.durationMs || 0;
      if (h.genre) genreCounts.set(h.genre, (genreCounts.get(h.genre) || 0) + 1);
      if (h.artist) artistCounts.set(h.artist, (artistCounts.get(h.artist) || 0) + 1);
    }
    const topGenre = [...genreCounts.entries()].sort((a, b) => b[1] - a[1])[0]?.[0] || 'Ambient';
    const topArtist = [...artistCounts.entries()].sort((a, b) => b[1] - a[1])[0]?.[0] || '—';
    return {
      plays: history.length,
      minutes: Math.max(1, Math.round(totalMs / 60000)),
      topGenre,
      topArtist,
    };
  }, [history]);

  // HTML5 Audio event handlers
  const onAudioTimeUpdate = () => {
    const audio = audioRef.current;
    if (!audio) return;
    const ms = audio.currentTime * 1000;
    setPositionMs(ms);
    if (loopA !== null && loopB !== null && loopB > loopA + 400 && ms >= loopB) {
      audio.currentTime = loopA / 1000;
      setPositionMs(loopA);
    }
  };

  const onAudioLoadedMetadata = () => {
    const audio = audioRef.current;
    if (!audio || !Number.isFinite(audio.duration) || audio.duration <= 0) return;
    const durMs = Math.round(audio.duration * 1000);
    setDurationMs(durMs);
    if (currentTrack?.isLocal && Math.abs(currentTrack.durationMs - durMs) > 2000) {
      setLocalTracks((prev) => prev.map((t) => (t.id === currentTrack.id ? { ...t, durationMs: durMs } : t)));
      setCurrentTrack((prev) => (prev ? { ...prev, durationMs: durMs } : prev));
    }
  };

  const onAudioEnded = () => {
    if (repeat === 'one' && audioRef.current) {
      audioRef.current.currentTime = 0;
      void audioRef.current.play();
      return;
    }
    if (repeat === 'all' || queue.findIndex((t) => t.id === currentTrack?.id) < queue.length - 1) {
      handleNext();
    } else {
      setIsPlaying(false);
    }
  };

  const onAudioError = () => {
    const audio = audioRef.current;
    if (currentTrack && !currentTrack.isLocal && useCorsAudio && corsRetryRef.current !== currentTrack.id) {
      // Retry without crossOrigin if remote stream omits CORS headers
      corsRetryRef.current = currentTrack.id;
      setUseCorsAudio(false);
      window.setTimeout(() => {
        if (!audio) return;
        audio.src = currentTrack.audioUri;
        audio
          .play()
          .then(() => {
            setIsPlaying(true);
            setIsBuffering(false);
          })
          .catch(() => {
            setIsBuffering(false);
            setIsPlaying(false);
          });
      }, 60);
      return;
    }
    setIsBuffering(false);
    setIsPlaying(false);
    showToast('Stream unavailable — try another version');
  };

  const activePlaylist =
    typeof librarySection === 'object' ? playlists.find((p) => p.id === librarySection.playlistId) || null : null;

  const displayedCollectionTracks = useMemo(() => {
    let base: Track[] = [];
    if (librarySection === 'favorites') base = favorites;
    else if (librarySection === 'local') base = localTracks;
    else if (activePlaylist) base = activePlaylist.tracks;
    const q = collectionQuery.trim().toLowerCase();
    const filtered = q
      ? base.filter((t) => t.title.toLowerCase().includes(q) || t.artist.toLowerCase().includes(q))
      : base;
    return sortTracks(filtered, collectionSort);
  }, [librarySection, favorites, localTracks, activePlaylist, collectionQuery, collectionSort]);

  const progressRatio = durationMs > 0 ? Math.min(1, positionMs / durationMs) : 0;

  return (
    <div className="relative min-h-screen overflow-x-hidden text-pearl">
      <AmbientBackdrop palette={palette} intensity={1} />

      {/* Hidden Audio Element & File Importer */}
      <audio
        ref={audioRef}
        crossOrigin={useCorsAudio ? 'anonymous' : undefined}
        preload="auto"
        onTimeUpdate={onAudioTimeUpdate}
        onLoadedMetadata={onAudioLoadedMetadata}
        onWaiting={() => setIsBuffering(true)}
        onPlaying={() => {
          setIsBuffering(false);
          setIsPlaying(true);
        }}
        onPause={() => setIsPlaying(false)}
        onEnded={onAudioEnded}
        onError={onAudioError}
      />
      <input
        ref={fileInputRef}
        type="file"
        accept="audio/*"
        multiple
        onChange={handleImportFiles}
        className="hidden"
      />

      {/* Layout Shell: Desktop sidebar + Main content */}
      <div className="mx-auto flex min-h-screen max-w-6xl">
        {/* Desktop Sidebar */}
        <aside className="sticky top-0 hidden h-screen w-60 shrink-0 flex-col justify-between p-5 md:flex">
          <div>
            <div className="mb-8 flex items-center gap-3 px-2">
              <div
                className="flex h-10 w-10 items-center justify-center rounded-2xl shadow-lg"
                style={{ background: `linear-gradient(135deg, ${palette.primary}, ${palette.secondary})` }}
              >
                <Sparkles className="h-5 w-5 text-obsidian" />
              </div>
              <div>
                <p className="font-display text-lg font-bold leading-none text-pearl">Gravity</p>
                <p className="text-[11px] text-slateMuted">Ambient Music Player</p>
              </div>
            </div>

            <nav className="space-y-1.5">
              {(
                [
                  { id: 'home', label: 'Discover', icon: Home },
                  { id: 'search', label: 'Search', icon: Search },
                  { id: 'library', label: 'Library', icon: Library },
                ] as const
              ).map(({ id, label, icon: Icon }) => {
                const active = tab === id;
                return (
                  <button
                    key={id}
                    onClick={() => {
                      setTab(id);
                      if (id === 'library') setLibrarySection('overview');
                    }}
                    className="flex w-full items-center gap-3 rounded-2xl px-3.5 py-2.5 text-sm font-semibold transition"
                    style={{
                      backgroundColor: active ? `${palette.primary}28` : 'transparent',
                      color: active ? '#F5F7FD' : '#A2ABC4',
                    }}
                  >
                    <Icon className="h-4 w-4" style={active ? { color: palette.primary } : undefined} />
                    <span>{label}</span>
                  </button>
                );
              })}
            </nav>

            <div className="mt-8 space-y-2 border-t border-white/10 pt-5">
              <button
                onClick={() => setSonicLabOpen(true)}
                className="glass-panel flex w-full items-center justify-between rounded-2xl px-3.5 py-2.5 text-xs font-semibold text-pearl transition hover:bg-white/10"
              >
                <span className="flex items-center gap-2.5">
                  <SlidersHorizontal className="h-4 w-4" style={{ color: palette.secondary }} />
                  Sonic Lab
                </span>
                {sonicLabActive && (
                  <span className="h-2 w-2 rounded-full" style={{ backgroundColor: palette.secondary }} />
                )}
              </button>
              <button
                onClick={() => fileInputRef.current?.click()}
                className="glass-panel flex w-full items-center gap-2.5 rounded-2xl px-3.5 py-2.5 text-xs font-semibold text-pearl transition hover:bg-white/10"
              >
                <Upload className="h-4 w-4" style={{ color: palette.tertiary }} />
                Import Local Audio
              </button>
            </div>
          </div>

          <div className="glass-panel rounded-2xl p-3.5 text-[11px] leading-relaxed text-slateMuted">
            <div className="mb-1 flex items-center gap-1.5 font-semibold text-pearl/90">
              <ShieldCheck className="h-3.5 w-3.5 text-emerald-400" />
              Privacy-first
            </div>
            Zero accounts or tracking. Playlists and Lyric Moments live locally in your browser.
          </div>
        </aside>

        {/* Main Scroll Area */}
        <main className="min-w-0 flex-1 px-4 pb-44 pt-5 sm:px-6 md:pb-32 md:pt-7">
          {/* ==================== HOME TAB ==================== */}
          {tab === 'home' && (
            <div className="space-y-6">
              <header className="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <p className="font-display text-xs font-semibold uppercase tracking-[0.2em] text-slateMuted">
                    {getGreeting()}
                  </p>
                  <h1 className="font-display text-3xl font-bold tracking-tight text-pearl">Gravity Music</h1>
                </div>
                <div className="flex items-center gap-2 md:hidden">
                  <button
                    onClick={() => setSonicLabOpen(true)}
                    className="glass-panel relative inline-flex items-center gap-1.5 rounded-full px-3.5 py-2 text-xs font-semibold text-pearl"
                  >
                    <SlidersHorizontal className="h-3.5 w-3.5" style={{ color: palette.secondary }} />
                    Sonic Lab
                    {sonicLabActive && (
                      <span
                        className="h-1.5 w-1.5 rounded-full"
                        style={{ backgroundColor: palette.secondary }}
                      />
                    )}
                  </button>
                  <button
                    onClick={() => fileInputRef.current?.click()}
                    className="glass-panel inline-flex items-center gap-1.5 rounded-full px-3.5 py-2 text-xs font-semibold text-pearl"
                  >
                    <Upload className="h-3.5 w-3.5" style={{ color: palette.tertiary }} />
                    Import
                  </button>
                </div>
              </header>

              {/* Hero Card */}
              <section
                className="glass-panel relative overflow-hidden rounded-3xl p-5 sm:p-7"
                style={{
                  background: `linear-gradient(125deg, ${palette.primary}2b, rgba(13,18,32,0.72) 55%, ${palette.secondary}22)`,
                }}
              >
                <div className="relative z-10 max-w-xl space-y-3">
                  <div className="inline-flex items-center gap-1.5 rounded-full border border-white/15 bg-white/10 px-3 py-1 font-display text-[10px] font-semibold uppercase tracking-widest text-pearl/90">
                    <Compass className="h-3 w-3" style={{ color: palette.secondary }} />
                    {selectedMood.label} Orbit
                  </div>
                  <h2 className="font-display text-2xl font-bold text-pearl sm:text-3xl">
                    {selectedMood.subtitle}
                  </h2>
                  <p className="text-xs leading-relaxed text-pearl/75 sm:text-sm">
                    Full-length open tracks from Audius &amp; Internet Archive, live synced lyrics via LRCLIB,
                    and real-time Web Audio soundscapes.
                  </p>
                  <div className="flex flex-wrap items-center gap-2.5 pt-1">
                    <button
                      onClick={() => {
                        if (moodTracks.length > 0) {
                          playTrack(moodTracks[0], moodTracks);
                          setNowPlayingOpen(true);
                        }
                      }}
                      className="inline-flex items-center gap-2 rounded-full px-5 py-2.5 text-xs font-bold text-obsidian shadow-lg transition hover:scale-[1.02]"
                      style={{ background: `linear-gradient(135deg, ${palette.primary}, ${palette.secondary})` }}
                    >
                      <Play className="h-3.5 w-3.5 fill-current" />
                      Play Mix
                    </button>
                    <button
                      onClick={() => setSonicLabOpen(true)}
                      className="rounded-full border border-white/15 bg-white/10 px-4 py-2.5 text-xs font-semibold text-pearl transition hover:bg-white/15"
                    >
                      Mix Soundscape
                    </button>
                    <button
                      onClick={() => setTab('search')}
                      className="rounded-full border border-white/15 bg-white/5 px-4 py-2.5 text-xs font-semibold text-pearl/85 transition hover:bg-white/10"
                    >
                      Search Lyrics &amp; OSTs
                    </button>
                  </div>
                </div>
              </section>

              {/* Mood Chips */}
              <div className="flex gap-2 overflow-x-auto pb-1">
                {CURATED_MOODS.map((mood) => {
                  const active = selectedMood.id === mood.id;
                  return (
                    <button
                      key={mood.id}
                      onClick={() => setSelectedMood(mood)}
                      className="shrink-0 rounded-full border px-4 py-2 text-xs font-semibold transition"
                      style={{
                        backgroundColor: active ? `${mood.accent}36` : 'rgba(255,255,255,0.05)',
                        borderColor: active ? `${mood.accent}aa` : 'rgba(255,255,255,0.12)',
                        color: active ? '#F5F7FD' : '#A2ABC4',
                      }}
                    >
                      {mood.label}
                    </button>
                  );
                })}
              </div>

              {/* Horizontal Featured Showcase */}
              {!moodLoading && moodTracks.length > 0 && (
                <section>
                  <h3 className="mb-3 font-display text-base font-bold text-pearl">In This Orbit</h3>
                  <div className="flex gap-3.5 overflow-x-auto pb-2">
                    {moodTracks.slice(0, 8).map((track) => (
                      <button
                        key={track.id}
                        onClick={() => playTrack(track, moodTracks)}
                        className="glass-panel group w-40 shrink-0 overflow-hidden rounded-2xl p-2.5 text-left transition hover:bg-white/10 sm:w-44"
                      >
                        <div className="relative aspect-square w-full overflow-hidden rounded-xl bg-white/10">
                          {track.artworkUrl ? (
                            <img
                              src={track.artworkUrl}
                              alt={track.title}
                              className="h-full w-full object-cover transition duration-500 group-hover:scale-105"
                            />
                          ) : (
                            <div className="flex h-full w-full items-center justify-center">
                              <Music className="h-8 w-8 text-pearl/60" />
                            </div>
                          )}
                          <span className="absolute bottom-2 right-2 flex h-8 w-8 items-center justify-center rounded-full bg-obsidian/80 text-pearl opacity-0 shadow-lg backdrop-blur-md transition group-hover:opacity-100">
                            <Play className="ml-0.5 h-3.5 w-3.5 fill-current" />
                          </span>
                        </div>
                        <p className="mt-2.5 truncate text-xs font-semibold text-pearl">{track.title}</p>
                        <p className="truncate text-[11px] text-slateMuted">{track.artist}</p>
                      </button>
                    ))}
                  </div>
                </section>
              )}

              {/* Recently Played */}
              {recentTracks.length > 0 && (
                <section>
                  <h3 className="mb-3 font-display text-base font-bold text-pearl">Recently Played</h3>
                  <div className="flex gap-2.5 overflow-x-auto pb-1">
                    {recentTracks.slice(0, 8).map((track) => (
                      <button
                        key={track.id}
                        onClick={() => playTrack(track, recentTracks)}
                        className="glass-panel flex shrink-0 items-center gap-2.5 rounded-full py-1.5 pl-1.5 pr-4 transition hover:bg-white/10"
                      >
                        <div className="h-8 w-8 overflow-hidden rounded-full bg-white/10">
                          {track.artworkUrl ? (
                            <img src={track.artworkUrl} alt={track.title} className="h-full w-full object-cover" />
                          ) : (
                            <div className="flex h-full w-full items-center justify-center">
                              <Music className="h-3.5 w-3.5 text-pearl/70" />
                            </div>
                          )}
                        </div>
                        <span className="max-w-[140px] truncate text-xs font-medium text-pearl">{track.title}</span>
                      </button>
                    ))}
                  </div>
                </section>
              )}

              {/* Your Gravity Taste Card */}
              {tasteSummary && (
                <section className="glass-panel flex flex-wrap items-center justify-between gap-4 rounded-3xl p-4 sm:p-5">
                  <div>
                    <p className="font-display text-[10px] font-semibold uppercase tracking-[0.2em] text-slateMuted">
                      Your Gravity · On-Device
                    </p>
                    <h3 className="mt-1 font-display text-lg font-bold text-pearl">
                      Drifting toward {tasteSummary.topGenre}
                    </h3>
                    <p className="text-xs text-slateMuted">Top artist: {tasteSummary.topArtist}</p>
                  </div>
                  <div className="flex items-center gap-5">
                    <div className="text-center">
                      <p className="font-display text-xl font-bold" style={{ color: palette.primary }}>
                        {tasteSummary.plays}
                      </p>
                      <p className="text-[10px] uppercase tracking-wider text-slateMuted">Plays</p>
                    </div>
                    <div className="text-center">
                      <p className="font-display text-xl font-bold" style={{ color: palette.secondary }}>
                        {tasteSummary.minutes}
                      </p>
                      <p className="text-[10px] uppercase tracking-wider text-slateMuted">Minutes</p>
                    </div>
                  </div>
                </section>
              )}

              {/* Curated List */}
              <section>
                <div className="mb-3 flex items-center justify-between">
                  <h3 className="font-display text-base font-bold text-pearl">Full-Length Tracks</h3>
                  <span className="font-display text-[11px] text-slateMuted">
                    {moodTracks.length} songs · Audius
                  </span>
                </div>
                {moodLoading ? (
                  <div className="glass-panel flex flex-col items-center justify-center gap-2 rounded-3xl py-16 text-slateMuted">
                    <Loader2 className="h-6 w-6 animate-spin" style={{ color: palette.primary }} />
                    <p className="text-xs">Loading full-length tracks…</p>
                  </div>
                ) : moodTracks.length === 0 ? (
                  <div className="glass-panel rounded-3xl p-8 text-center text-sm text-slateMuted">
                    Could not reach Audius right now. Try switching moods, searching, or importing local audio.
                  </div>
                ) : (
                  <div className="glass-panel space-y-1 rounded-3xl p-2 sm:p-3">
                    {moodTracks.map((track) => (
                      <TrackRow
                        key={track.id}
                        track={track}
                        palette={palette}
                        isCurrent={currentTrack?.id === track.id}
                        isPlaying={isPlaying}
                        isFavorite={favoriteIds.has(track.id)}
                        onPlay={() => playTrack(track, moodTracks)}
                        onToggleFavorite={() => toggleFavorite(track)}
                        onAddToPlaylist={() => setPlaylistModalTrack(track)}
                        onOpenFullSong={track.isPreviewOnly ? () => setFullSongTrack(track) : undefined}
                      />
                    ))}
                  </div>
                )}
              </section>
            </div>
          )}

          {/* ==================== SEARCH TAB ==================== */}
          {tab === 'search' && (
            <div className="space-y-5">
              <header>
                <h1 className="font-display text-3xl font-bold tracking-tight text-pearl">Search</h1>
                <p className="mt-1 text-xs text-slateMuted">
                  Parallel lookup across Audius, Internet Archive, iTunes OSTs &amp; LRCLIB lyrics.
                </p>
              </header>

              {/* Search Input */}
              <div className="glass-panel flex items-center gap-2.5 rounded-2xl px-4 py-3">
                <Search className="h-4 w-4 shrink-0 text-slateMuted" />
                <input
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Search a song, movie OST, artist, or type lyrics…"
                  className="w-full bg-transparent text-sm text-pearl placeholder:text-slateMuted/70 focus:outline-none"
                />
                {searchQuery && (
                  <button
                    onClick={() => setSearchQuery('')}
                    aria-label="Clear search"
                    className="flex h-7 w-7 items-center justify-center rounded-full bg-white/10 text-pearl/80 hover:bg-white/15"
                  >
                    <X className="h-3.5 w-3.5" />
                  </button>
                )}
              </div>

              {/* Filter Pills + Hide Previews Toggle */}
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap gap-1.5">
                  {(
                    [
                      { id: 'all', label: 'All' },
                      { id: 'lyrics', label: 'Lyrics' },
                      { id: 'soundtracks', label: 'Soundtracks' },
                      { id: 'full', label: 'Full Tracks' },
                    ] as { id: SearchFilter; label: string }[]
                  ).map((f) => {
                    const active = searchFilter === f.id;
                    return (
                      <button
                        key={f.id}
                        onClick={() => setSearchFilter(f.id)}
                        className="rounded-full border px-3.5 py-1.5 text-xs font-semibold transition"
                        style={{
                          backgroundColor: active ? `${palette.primary}38` : 'rgba(255,255,255,0.05)',
                          borderColor: active ? `${palette.primary}aa` : 'rgba(255,255,255,0.12)',
                          color: active ? '#F5F7FD' : '#A2ABC4',
                        }}
                      >
                        {f.label}
                      </button>
                    );
                  })}
                </div>

                <button
                  onClick={() => setHidePreviews((v) => !v)}
                  className="rounded-full border px-3 py-1.5 text-xs font-semibold transition"
                  style={{
                    backgroundColor: hidePreviews ? 'rgba(52,211,153,0.2)' : 'rgba(255,255,255,0.05)',
                    borderColor: hidePreviews ? 'rgba(52,211,153,0.55)' : 'rgba(255,255,255,0.12)',
                    color: hidePreviews ? '#6EE7B7' : '#A2ABC4',
                  }}
                >
                  {hidePreviews ? 'Hiding 30s Previews' : 'Hide 30s Previews'}
                </button>
              </div>

              {/* Quick Suggestions when empty */}
              {!searchQuery.trim() && (
                <div className="space-y-4">
                  <div className="glass-panel rounded-3xl p-4 sm:p-5">
                    <p className="mb-3 font-display text-xs font-semibold uppercase tracking-wider text-slateMuted">
                      Try Searching
                    </p>
                    <div className="flex flex-wrap gap-2">
                      {QUICK_SEARCHES.map((term) => (
                        <button
                          key={term}
                          onClick={() => setSearchQuery(term)}
                          className="rounded-full border border-white/12 bg-white/[0.06] px-3.5 py-1.5 text-xs font-medium text-pearl/90 transition hover:bg-white/12"
                        >
                          {term}
                        </button>
                      ))}
                    </div>
                  </div>

                  <button
                    onClick={() => fileInputRef.current?.click()}
                    className="glass-panel flex w-full items-center justify-between rounded-3xl p-4 text-left transition hover:bg-white/10"
                  >
                    <div className="flex items-center gap-3">
                      <span
                        className="flex h-11 w-11 items-center justify-center rounded-2xl"
                        style={{ backgroundColor: `${palette.tertiary}28`, color: palette.tertiary }}
                      >
                        <Upload className="h-5 w-5" />
                      </span>
                      <div>
                        <p className="text-sm font-semibold text-pearl">Play Local Audio Files</p>
                        <p className="text-xs text-slateMuted">
                          MP3, M4A, WAV, FLAC or OGG — stays 100% on your device
                        </p>
                      </div>
                    </div>
                    <Plus className="h-5 w-5 text-slateMuted" />
                  </button>
                </div>
              )}

              {/* Results */}
              {searchQuery.trim() && searchLoading && (
                <div className="glass-panel flex flex-col items-center justify-center gap-2 rounded-3xl py-16 text-slateMuted">
                  <Loader2 className="h-6 w-6 animate-spin" style={{ color: palette.primary }} />
                  <p className="text-xs">Searching Audius, Archive, iTunes &amp; LRCLIB…</p>
                </div>
              )}

              {searchQuery.trim() && !searchLoading && hasSearched && searchResults.length === 0 && (
                <div className="glass-panel rounded-3xl p-8 text-center">
                  <p className="font-display text-sm font-semibold text-pearl">No matches found</p>
                  <p className="mt-1 text-xs text-slateMuted">
                    Try fewer words, turn off “Hide 30s Previews”, or switch the filter back to All.
                  </p>
                </div>
              )}

              {searchQuery.trim() && !searchLoading && searchResults.length > 0 && (
                <div className="space-y-2">
                  <div className="flex items-center justify-between px-1 text-xs text-slateMuted">
                    <span>{searchResults.length} results</span>
                    <span>Full tracks prioritized first</span>
                  </div>
                  <div className="glass-panel space-y-1 rounded-3xl p-2 sm:p-3">
                    {searchResults.map((track) => (
                      <TrackRow
                        key={track.id}
                        track={track}
                        palette={palette}
                        isCurrent={currentTrack?.id === track.id}
                        isPlaying={isPlaying}
                        isFavorite={favoriteIds.has(track.id)}
                        onPlay={() => playTrack(track, searchResults)}
                        onToggleFavorite={() => toggleFavorite(track)}
                        onAddToPlaylist={() => setPlaylistModalTrack(track)}
                        onOpenFullSong={track.isPreviewOnly ? () => setFullSongTrack(track) : undefined}
                      />
                    ))}
                  </div>
                </div>
              )}
            </div>
          )}

          {/* ==================== LIBRARY TAB ==================== */}
          {tab === 'library' && (
            <div className="space-y-6">
              {librarySection === 'overview' ? (
                <>
                  <header className="flex flex-wrap items-center justify-between gap-3">
                    <div>
                      <h1 className="font-display text-3xl font-bold tracking-tight text-pearl">Library</h1>
                      <p className="mt-1 flex items-center gap-1.5 text-xs text-slateMuted">
                        <ShieldCheck className="h-3.5 w-3.5 text-emerald-400" />
                        Stored locally in your browser
                      </p>
                    </div>
                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => fileInputRef.current?.click()}
                        className="glass-panel inline-flex items-center gap-1.5 rounded-full px-3.5 py-2 text-xs font-semibold text-pearl hover:bg-white/10"
                      >
                        <Upload className="h-3.5 w-3.5" style={{ color: palette.secondary }} />
                        Import Audio
                      </button>
                      <button
                        onClick={() => setCreatePlaylistOpen(true)}
                        className="inline-flex items-center gap-1.5 rounded-full px-4 py-2 text-xs font-bold text-obsidian shadow-lg"
                        style={{ background: `linear-gradient(135deg, ${palette.primary}, ${palette.secondary})` }}
                      >
                        <FolderPlus className="h-3.5 w-3.5" />
                        New Playlist
                      </button>
                    </div>
                  </header>

                  {/* Core Collections */}
                  <div className="grid gap-3 sm:grid-cols-2">
                    <button
                      onClick={() => {
                        setCollectionQuery('');
                        setLibrarySection('favorites');
                      }}
                      className="glass-panel flex items-center gap-4 rounded-3xl p-4 text-left transition hover:bg-white/10"
                    >
                      <div
                        className="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl"
                        style={{ background: `linear-gradient(135deg, ${palette.tertiary}88, ${palette.primary}66)` }}
                      >
                        <Heart className="h-6 w-6 fill-current text-pearl" />
                      </div>
                      <div>
                        <p className="font-display text-base font-bold text-pearl">Liked Songs</p>
                        <p className="text-xs text-slateMuted">{favorites.length} saved tracks</p>
                      </div>
                    </button>

                    <button
                      onClick={() => {
                        setCollectionQuery('');
                        setLibrarySection('local');
                      }}
                      className="glass-panel flex items-center gap-4 rounded-3xl p-4 text-left transition hover:bg-white/10"
                    >
                      <div
                        className="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl"
                        style={{ background: `linear-gradient(135deg, ${palette.secondary}88, ${palette.primary}55)` }}
                      >
                        <HardDrive className="h-6 w-6 text-pearl" />
                      </div>
                      <div>
                        <p className="font-display text-base font-bold text-pearl">Device Audio</p>
                        <p className="text-xs text-slateMuted">{localTracks.length} imported files (this session)</p>
                      </div>
                    </button>
                  </div>

                  {/* Lyric Moments Shelf */}
                  <section>
                    <div className="mb-3 flex items-center justify-between">
                      <div className="flex items-center gap-2">
                        <Bookmark className="h-4 w-4" style={{ color: palette.primary }} />
                        <h2 className="font-display text-base font-bold text-pearl">Lyric Moments</h2>
                      </div>
                      <span className="font-display text-xs text-slateMuted">{moments.length} saved</span>
                    </div>
                    {moments.length === 0 ? (
                      <div className="glass-panel rounded-3xl p-5 text-xs text-slateMuted">
                        Open a song’s Lyrics view and tap the bookmark icon on any line to save a glowing Lyric Moment card here.
                      </div>
                    ) : (
                      <div className="flex gap-3 overflow-x-auto pb-2">
                        {moments.map((m) => (
                          <div
                            key={m.id}
                            className="glass-panel flex w-64 shrink-0 flex-col justify-between rounded-3xl p-4"
                            style={{
                              background: `linear-gradient(145deg, ${palette.primary}22, rgba(13,18,32,0.75))`,
                            }}
                          >
                            <p className="font-display text-sm font-semibold leading-snug text-pearl">
                              “{m.lyricText}”
                            </p>
                            <div className="mt-4 flex items-end justify-between gap-2">
                              <button
                                onClick={() => {
                                  playTrack(m.track, undefined, m.timestampMs);
                                  setVisualMode('lyrics');
                                  setNowPlayingOpen(true);
                                }}
                                className="min-w-0 text-left hover:opacity-85"
                              >
                                <p className="truncate text-xs font-semibold" style={{ color: palette.primary }}>
                                  {m.track.title}
                                </p>
                                <p className="truncate text-[10px] text-slateMuted">
                                  {m.track.artist} · Jump to {formatDuration(m.timestampMs)}
                                </p>
                              </button>
                              <div className="flex shrink-0 items-center gap-1">
                                <button
                                  onClick={() => handleShareLyric(m.lyricText, m.track)}
                                  aria-label="Share lyric moment"
                                  className="flex h-7 w-7 items-center justify-center rounded-full bg-white/10 text-pearl hover:bg-white/20"
                                >
                                  <Share2 className="h-3.5 w-3.5" />
                                </button>
                                <button
                                  onClick={() => setMoments((prev) => prev.filter((x) => x.id !== m.id))}
                                  aria-label="Delete lyric moment"
                                  className="flex h-7 w-7 items-center justify-center rounded-full bg-white/10 text-slateMuted hover:bg-white/20 hover:text-rose-400"
                                >
                                  <Trash2 className="h-3.5 w-3.5" />
                                </button>
                              </div>
                            </div>
                          </div>
                        ))}
                      </div>
                    )}
                  </section>

                  {/* Playlists Grid */}
                  <section>
                    <h2 className="mb-3 font-display text-base font-bold text-pearl">Your Playlists</h2>
                    {playlists.length === 0 ? (
                      <div className="glass-panel rounded-3xl p-8 text-center">
                        <p className="text-sm font-semibold text-pearl">No playlists yet</p>
                        <p className="mt-1 text-xs text-slateMuted">
                          Bundle favorite songs, movie soundtracks, and lyric finds into custom playlists.
                        </p>
                        <button
                          onClick={() => setCreatePlaylistOpen(true)}
                          className="mt-4 rounded-full border border-white/15 bg-white/10 px-4 py-2 text-xs font-semibold text-pearl hover:bg-white/15"
                        >
                          Create First Playlist
                        </button>
                      </div>
                    ) : (
                      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                        {playlists.map((pl) => (
                          <button
                            key={pl.id}
                            onClick={() => {
                              setCollectionQuery('');
                              setLibrarySection({ playlistId: pl.id });
                            }}
                            className="glass-panel flex flex-col justify-between rounded-3xl p-4 text-left transition hover:bg-white/10"
                          >
                            <div className="flex items-center gap-3">
                              <div
                                className="flex h-12 w-12 shrink-0 items-center justify-center overflow-hidden rounded-2xl"
                                style={{ backgroundColor: `${palette.primary}2e` }}
                              >
                                {pl.tracks[0]?.artworkUrl ? (
                                  <img
                                    src={pl.tracks[0].artworkUrl}
                                    alt={pl.name}
                                    className="h-full w-full object-cover"
                                  />
                                ) : (
                                  <Music className="h-5 w-5" style={{ color: palette.primary }} />
                                )}
                              </div>
                              <div className="min-w-0">
                                <p className="truncate font-display text-sm font-bold text-pearl">{pl.name}</p>
                                <p className="text-xs text-slateMuted">{pl.tracks.length} tracks</p>
                              </div>
                            </div>
                          </button>
                        ))}
                      </div>
                    )}
                  </section>
                </>
              ) : (
                /* Collection Detail View */
                <div className="space-y-4">
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    <div className="flex items-center gap-3">
                      <button
                        onClick={() => setLibrarySection('overview')}
                        className="glass-panel rounded-full px-3.5 py-1.5 text-xs font-semibold text-pearl hover:bg-white/10"
                      >
                        ← Library
                      </button>
                      <h1 className="font-display text-2xl font-bold text-pearl">
                        {librarySection === 'favorites'
                          ? 'Liked Songs'
                          : librarySection === 'local'
                            ? 'Device Audio'
                            : activePlaylist?.name || 'Playlist'}
                      </h1>
                    </div>
                    {activePlaylist && (
                      <button
                        onClick={() => deletePlaylist(activePlaylist.id)}
                        className="inline-flex items-center gap-1.5 rounded-full border border-rose-400/30 bg-rose-500/15 px-3 py-1.5 text-xs font-semibold text-rose-200 hover:bg-rose-500/25"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                        Delete
                      </button>
                    )}
                  </div>

                  {/* Filter + Sort */}
                  <div className="flex flex-wrap items-center gap-2">
                    <div className="glass-panel flex min-w-[200px] flex-1 items-center gap-2 rounded-2xl px-3.5 py-2">
                      <Search className="h-3.5 w-3.5 text-slateMuted" />
                      <input
                        value={collectionQuery}
                        onChange={(e) => setCollectionQuery(e.target.value)}
                        placeholder="Filter this collection…"
                        className="w-full bg-transparent text-xs text-pearl placeholder:text-slateMuted/70 focus:outline-none"
                      />
                    </div>
                    <div className="flex gap-1.5">
                      {(['newest', 'title', 'artist', 'longest'] as CollectionSort[]).map((s) => (
                        <button
                          key={s}
                          onClick={() => setCollectionSort(s)}
                          className="rounded-full border px-3 py-1.5 text-[11px] font-semibold capitalize transition"
                          style={{
                            backgroundColor: collectionSort === s ? `${palette.primary}38` : 'rgba(255,255,255,0.05)',
                            borderColor: collectionSort === s ? `${palette.primary}aa` : 'rgba(255,255,255,0.12)',
                            color: collectionSort === s ? '#F5F7FD' : '#A2ABC4',
                          }}
                        >
                          {s}
                        </button>
                      ))}
                    </div>
                  </div>

                  {displayedCollectionTracks.length === 0 ? (
                    <div className="glass-panel rounded-3xl p-10 text-center text-xs text-slateMuted">
                      No tracks in this collection yet.
                    </div>
                  ) : (
                    <div className="glass-panel space-y-1 rounded-3xl p-2 sm:p-3">
                      {displayedCollectionTracks.map((track) => (
                        <TrackRow
                          key={track.id}
                          track={track}
                          palette={palette}
                          isCurrent={currentTrack?.id === track.id}
                          isPlaying={isPlaying}
                          isFavorite={favoriteIds.has(track.id)}
                          onPlay={() => playTrack(track, displayedCollectionTracks)}
                          onToggleFavorite={() => toggleFavorite(track)}
                          onAddToPlaylist={() => setPlaylistModalTrack(track)}
                          onOpenFullSong={track.isPreviewOnly ? () => setFullSongTrack(track) : undefined}
                          onRemove={
                            activePlaylist
                              ? () => removeTrackFromPlaylist(activePlaylist.id, track.id)
                              : librarySection === 'favorites'
                                ? () => toggleFavorite(track)
                                : librarySection === 'local'
                                  ? () => setLocalTracks((prev) => prev.filter((x) => x.id !== track.id))
                                  : undefined
                          }
                        />
                      ))}
                    </div>
                  )}
                </div>
              )}
            </div>
          )}
        </main>
      </div>

      {/* Floating Mini Player */}
      {currentTrack && !nowPlayingOpen && (
        <div className="fixed bottom-[78px] left-3 right-3 z-30 mx-auto max-w-2xl md:bottom-5 md:left-[264px] md:right-6">
          <div
            onClick={() => setNowPlayingOpen(true)}
            className="glass-panel-strong relative cursor-pointer overflow-hidden rounded-2xl px-3 py-2.5 shadow-2xl transition hover:bg-white/[0.11]"
          >
            {/* Top progress hairline */}
            <div className="pointer-events-none absolute inset-x-0 top-0 h-[2px] bg-white/10">
              <div
                className="h-full transition-all duration-150"
                style={{ width: `${progressRatio * 100}%`, backgroundColor: palette.primary }}
              />
            </div>

            <div className="flex items-center gap-3">
              <div className="h-11 w-11 shrink-0 overflow-hidden rounded-xl bg-white/10">
                {currentTrack.artworkUrl ? (
                  <img src={currentTrack.artworkUrl} alt={currentTrack.title} className="h-full w-full object-cover" />
                ) : (
                  <div className="flex h-full w-full items-center justify-center">
                    <Music className="h-5 w-5 text-pearl/70" />
                  </div>
                )}
              </div>

              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-semibold text-pearl">{currentTrack.title}</p>
                <p className="truncate text-xs text-slateMuted">{currentTrack.artist}</p>
              </div>

              <div className="flex shrink-0 items-center gap-0.5" onClick={(e) => e.stopPropagation()}>
                {currentTrack.isPreviewOnly && (
                  <button
                    onClick={() => setFullSongTrack(currentTrack)}
                    title="Open Full Song"
                    className="hidden h-9 w-9 items-center justify-center rounded-full text-pink-300 hover:bg-white/10 sm:flex"
                  >
                    <ExternalLink className="h-4 w-4" />
                  </button>
                )}
                <button
                  onClick={handlePrev}
                  aria-label="Previous"
                  className="hidden h-9 w-9 items-center justify-center rounded-full text-pearl/85 hover:bg-white/10 sm:flex"
                >
                  <SkipBack className="h-4 w-4 fill-current" />
                </button>
                <button
                  onClick={handlePlayPause}
                  aria-label={isPlaying ? 'Pause' : 'Play'}
                  className="flex h-10 w-10 items-center justify-center rounded-full text-obsidian shadow-lg"
                  style={{ background: `linear-gradient(135deg, ${palette.primary}, ${palette.secondary})` }}
                >
                  {isBuffering ? (
                    <Loader2 className="h-4 w-4 animate-spin" />
                  ) : isPlaying ? (
                    <Pause className="h-4 w-4 fill-current" />
                  ) : (
                    <Play className="ml-0.5 h-4 w-4 fill-current" />
                  )}
                </button>
                <button
                  onClick={handleNext}
                  aria-label="Next"
                  className="flex h-9 w-9 items-center justify-center rounded-full text-pearl/85 hover:bg-white/10"
                >
                  <SkipForward className="h-4 w-4 fill-current" />
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Mobile Floating Pill Bottom Nav */}
      <nav className="fixed bottom-3 left-1/2 z-30 flex -translate-x-1/2 items-center gap-1 rounded-full border border-white/15 bg-obsidian/80 p-1.5 shadow-2xl backdrop-blur-xl md:hidden">
        {(
          [
            { id: 'home', label: 'Home', icon: Home },
            { id: 'search', label: 'Search', icon: Search },
            { id: 'library', label: 'Library', icon: Library },
          ] as const
        ).map(({ id, label, icon: Icon }) => {
          const active = tab === id;
          return (
            <button
              key={id}
              onClick={() => {
                setTab(id);
                if (id === 'library') setLibrarySection('overview');
              }}
              className="flex items-center gap-1.5 rounded-full px-4 py-2 text-xs font-semibold transition"
              style={{
                backgroundColor: active ? `${palette.primary}38` : 'transparent',
                color: active ? '#F5F7FD' : '#A2ABC4',
              }}
            >
              <Icon className="h-4 w-4" style={active ? { color: palette.primary } : undefined} />
              <span>{label}</span>
            </button>
          );
        })}
      </nav>

      {/* Full-Screen Now Playing */}
      <NowPlayingModal
        open={nowPlayingOpen}
        track={currentTrack}
        palette={palette}
        isPlaying={isPlaying}
        isBuffering={isBuffering}
        positionMs={positionMs}
        durationMs={durationMs}
        shuffle={shuffle}
        repeat={repeat}
        isFavorite={currentTrack ? favoriteIds.has(currentTrack.id) : false}
        visualMode={visualMode}
        orbitStyle={orbitStyle}
        lyrics={lyrics}
        lyricsLoading={lyricsLoading}
        loopA={loopA}
        loopB={loopB}
        sonicLabActive={sonicLabActive}
        speed={speed}
        sleepRemainingSec={sleepRemainingSec}
        queue={queue}
        onClose={() => setNowPlayingOpen(false)}
        onPlayPause={handlePlayPause}
        onPrev={handlePrev}
        onNext={handleNext}
        onSeek={handleSeek}
        onToggleShuffle={() => setShuffle((v) => !v)}
        onCycleRepeat={() => setRepeat((r) => (r === 'off' ? 'all' : r === 'all' ? 'one' : 'off'))}
        onToggleFavorite={() => currentTrack && toggleFavorite(currentTrack)}
        onAddToPlaylist={() => currentTrack && setPlaylistModalTrack(currentTrack)}
        onVisualModeChange={setVisualMode}
        onToggleOrbitStyle={() => setOrbitStyle((s) => (s === 'rings' ? 'spectrum' : 'rings'))}
        onSetLoopA={() => {
          setLoopA(positionMs);
          if (loopB !== null && loopB <= positionMs) setLoopB(null);
          showToast(`Loop start A set at ${formatDuration(positionMs)}`);
        }}
        onSetLoopB={() => {
          if (loopA === null) {
            setLoopA(Math.max(0, positionMs - 8000));
          }
          setLoopB(positionMs);
          showToast(`Loop end B set at ${formatDuration(positionMs)}`);
        }}
        onClearLoop={() => {
          setLoopA(null);
          setLoopB(null);
          showToast('A–B loop cleared');
        }}
        onOpenSonicLab={() => setSonicLabOpen(true)}
        onOpenFullSong={() => currentTrack && setFullSongTrack(currentTrack)}
        onSetSleepTimer={(minutes) => {
          setSleepRemainingSec(minutes ? minutes * 60 : null);
          showToast(minutes ? `Sleep timer set for ${minutes} min` : 'Sleep timer off');
        }}
        onBookmarkLyric={handleBookmarkLyric}
        onShareLyric={(text) => void handleShareLyric(text)}
        onSelectQueueTrack={(t) => playTrack(t, queue)}
      />

      {/* Sonic Lab Modal */}
      <SonicLabModal
        open={sonicLabOpen}
        palette={palette}
        soundscape={soundscape}
        speed={speed}
        preservesPitch={preservesPitch}
        activeVibeId={activeVibeId}
        eqGains={eqGains}
        bassBoost={bassBoost}
        activeEqPresetId={activeEqPresetId}
        onClose={() => setSonicLabOpen(false)}
        onSoundscapeChange={setSoundscape}
        onApplyVibe={(preset: VibePreset) => {
          setActiveVibeId(preset.id);
          setSpeed(preset.speed);
          setPreservesPitch(preset.preservesPitch);
        }}
        onSpeedChange={(val) => {
          setSpeed(val);
          setActiveVibeId('custom');
        }}
        onTogglePreservePitch={() => setPreservesPitch((v) => !v)}
        onApplyEqPreset={(preset: EqPreset) => {
          setActiveEqPresetId(preset.id);
          setEqGains([...preset.gains]);
          setBassBoost(preset.bassBoost);
        }}
        onEqBandChange={(idx, val) => {
          setActiveEqPresetId('custom');
          setEqGains((prev) => prev.map((g, i) => (i === idx ? val : g)));
        }}
        onBassBoostChange={(val) => {
          setActiveEqPresetId('custom');
          setBassBoost(val);
        }}
        onResetAll={() => {
          setSoundscape(EMPTY_SOUNDSCAPE);
          setSpeed(1.0);
          setPreservesPitch(true);
          setActiveVibeId('original');
          setEqGains([...EQ_PRESETS[0].gains]);
          setBassBoost(0);
          setActiveEqPresetId('flat');
          showToast('Sonic Lab reset to neutral');
        }}
      />

      {/* Open Full Song Handoff Modal */}
      <FullSongModal
        track={fullSongTrack}
        palette={palette}
        onClose={() => setFullSongTrack(null)}
        onFindOpenVersions={(title) => {
          setTab('search');
          setSearchFilter('full');
          setHidePreviews(true);
          setSearchQuery(title);
          setNowPlayingOpen(false);
        }}
      />

      {/* Add to Playlist Modal */}
      {playlistModalTrack && (
        <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/65 p-0 backdrop-blur-sm sm:items-center sm:p-4">
          <div className="glass-panel-strong w-full max-w-md rounded-t-3xl p-5 sm:rounded-3xl">
            <div className="mb-4 flex items-center justify-between">
              <div className="min-w-0">
                <h2 className="font-display text-lg font-bold text-pearl">Add to Playlist</h2>
                <p className="truncate text-xs text-slateMuted">{playlistModalTrack.title}</p>
              </div>
              <button
                onClick={() => setPlaylistModalTrack(null)}
                aria-label="Close"
                className="flex h-9 w-9 items-center justify-center rounded-full bg-white/10 text-pearl hover:bg-white/15"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            {playlists.length > 0 && (
              <div className="mb-4 max-h-56 space-y-1.5 overflow-y-auto">
                {playlists.map((pl) => (
                  <button
                    key={pl.id}
                    onClick={() => addTrackToPlaylist(pl.id, playlistModalTrack)}
                    className="flex w-full items-center justify-between rounded-2xl border border-white/10 bg-white/5 px-3.5 py-2.5 text-left transition hover:bg-white/10"
                  >
                    <span className="truncate text-sm font-semibold text-pearl">{pl.name}</span>
                    <span className="text-xs text-slateMuted">{pl.tracks.length} tracks</span>
                  </button>
                ))}
              </div>
            )}

            <form
              onSubmit={(e) => {
                e.preventDefault();
                handleCreatePlaylist(newPlaylistName, playlistModalTrack);
              }}
              className="flex gap-2"
            >
              <input
                value={newPlaylistName}
                onChange={(e) => setNewPlaylistName(e.target.value)}
                placeholder="New playlist name…"
                className="min-w-0 flex-1 rounded-2xl border border-white/15 bg-white/5 px-3.5 py-2.5 text-xs text-pearl placeholder:text-slateMuted/70 focus:outline-none"
              />
              <button
                type="submit"
                className="rounded-2xl px-4 py-2.5 text-xs font-bold text-obsidian"
                style={{ background: `linear-gradient(135deg, ${palette.primary}, ${palette.secondary})` }}
              >
                Create &amp; Add
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Create Playlist Modal */}
      {createPlaylistOpen && (
        <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/65 p-0 backdrop-blur-sm sm:items-center sm:p-4">
          <div className="glass-panel-strong w-full max-w-sm rounded-t-3xl p-5 sm:rounded-3xl">
            <div className="mb-4 flex items-center justify-between">
              <h2 className="font-display text-lg font-bold text-pearl">New Playlist</h2>
              <button
                onClick={() => setCreatePlaylistOpen(false)}
                aria-label="Close"
                className="flex h-9 w-9 items-center justify-center rounded-full bg-white/10 text-pearl hover:bg-white/15"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                handleCreatePlaylist(newPlaylistName);
              }}
              className="space-y-3"
            >
              <input
                autoFocus
                value={newPlaylistName}
                onChange={(e) => setNewPlaylistName(e.target.value)}
                placeholder="e.g., Late Night Soundtracks"
                className="w-full rounded-2xl border border-white/15 bg-white/5 px-3.5 py-3 text-sm text-pearl placeholder:text-slateMuted/70 focus:outline-none"
              />
              <button
                type="submit"
                className="w-full rounded-2xl py-3 text-xs font-bold text-obsidian"
                style={{ background: `linear-gradient(135deg, ${palette.primary}, ${palette.secondary})` }}
              >
                Create Playlist
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Toast Notification */}
      {toast && (
        <div className="pointer-events-none fixed left-1/2 top-5 z-[60] -translate-x-1/2 rounded-full border border-white/15 bg-obsidian/90 px-4 py-2 text-xs font-semibold text-pearl shadow-2xl backdrop-blur-xl">
          {toast}
        </div>
      )}
    </div>
  );
}
