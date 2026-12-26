export interface Track {
  id: string;
  title: string;
  artist: string;
  album: string;
  artworkUrl: string | null;
  audioUri: string;
  durationMs: number;
  genre: string;
  isLocal: boolean;
  isPreviewOnly: boolean;
  isSoundtrack: boolean;
  source: 'audius' | 'archive' | 'itunes' | 'local';
  matchedLyricSnippet?: string | null;
}

export interface LyricLine {
  timeMs: number;
  text: string;
}

export interface LyricsData {
  trackId: string;
  lines: LyricLine[];
  isSynced: boolean;
  plainText?: string | null;
}

export interface LyricMoment {
  id: string;
  track: Track;
  lyricText: string;
  timestampMs: number;
  savedAt: number;
}

export interface Playlist {
  id: string;
  name: string;
  description: string;
  createdAt: number;
  tracks: Track[];
}

export interface PlayHistoryEntry {
  trackId: string;
  title: string;
  artist: string;
  genre: string;
  durationMs: number;
  playedAt: number;
}

export interface AmbientPalette {
  primary: string;
  secondary: string;
  tertiary: string;
  deepGlow: string;
}

export interface SoundscapeState {
  rain: number;
  vinyl: number;
  drone: number;
  breeze: number;
}

export interface VibePreset {
  id: string;
  label: string;
  speed: number;
  preservesPitch: boolean;
}

export interface EqPreset {
  id: string;
  label: string;
  gains: number[]; // 5 bands, -1..1
  bassBoost: number; // 0..1
}

export interface MoodMix {
  id: string;
  label: string;
  subtitle: string;
  query: string;
  audiusGenre?: string;
  accent: string;
}

export type SearchFilter = 'all' | 'lyrics' | 'soundtracks' | 'full';
export type RepeatMode = 'off' | 'all' | 'one';
export type PlayerVisualMode = 'artwork' | 'lyrics' | 'orbit';
export type OrbitStyle = 'rings' | 'spectrum';
export type AppTab = 'home' | 'search' | 'library';
export type CollectionSort = 'newest' | 'title' | 'artist' | 'longest';

export const DEFAULT_PALETTE: AmbientPalette = {
  primary: '#A78BFA',
  secondary: '#38BDF8',
  tertiary: '#F472B6',
  deepGlow: '#1A1538',
};

export const VIBE_PRESETS: VibePreset[] = [
  { id: 'original', label: 'Original', speed: 1.0, preservesPitch: true },
  { id: 'slowed', label: 'Slowed + Deep', speed: 0.84, preservesPitch: false },
  { id: 'tape_chill', label: 'Tape Chill', speed: 0.92, preservesPitch: false },
  { id: 'airy_lift', label: 'Airy Lift', speed: 1.08, preservesPitch: false },
  { id: 'nightcore', label: 'Nightcore', speed: 1.22, preservesPitch: false },
];

export const EQ_LABELS = ['60Hz', '230Hz', '910Hz', '3.6k', '14k'];

export const EQ_PRESETS: EqPreset[] = [
  { id: 'flat', label: 'Flat', gains: [0, 0, 0, 0, 0], bassBoost: 0 },
  { id: 'deep_bass', label: 'Deep Bass', gains: [0.75, 0.45, 0, 0.1, 0.15], bassBoost: 0.7 },
  { id: 'late_night', label: 'Late Night', gains: [0.35, 0.15, -0.2, 0.15, -0.1], bassBoost: 0.35 },
  { id: 'vocal_glow', label: 'Vocal Glow', gains: [-0.15, 0.05, 0.5, 0.45, 0.2], bassBoost: 0.15 },
  { id: 'dream_hall', label: 'Dream Hall', gains: [0.3, -0.1, 0.25, 0.55, 0.45], bassBoost: 0.4 },
  { id: 'bright', label: 'Bright', gains: [0, 0.05, 0.2, 0.55, 0.75], bassBoost: 0.1 },
];

export const CURATED_MOODS: MoodMix[] = [
  {
    id: 'trending',
    label: 'Trending',
    subtitle: 'Full-length songs rising right now',
    query: 'electronic chill',
    accent: '#A78BFA',
  },
  {
    id: 'ambient',
    label: 'Ambient',
    subtitle: 'Atmospheric horizons & nocturnal drift',
    query: 'ambient dream',
    audiusGenre: 'Ambient',
    accent: '#5EEAD4',
  },
  {
    id: 'lofi',
    label: 'Lo-Fi',
    subtitle: 'Warm tape beats for calm focus',
    query: 'lofi beats',
    audiusGenre: 'Lo-Fi',
    accent: '#93C5FD',
  },
  {
    id: 'electronic',
    label: 'Electronic',
    subtitle: 'Full-spectrum synths & deep pulse',
    query: 'melodic house',
    audiusGenre: 'Electronic',
    accent: '#F472B6',
  },
  {
    id: 'hiphop',
    label: 'Hip-Hop',
    subtitle: 'Late-night grooves & heavy low-end',
    query: 'chill hip hop',
    audiusGenre: 'Hip-Hop/Rap',
    accent: '#FBBF24',
  },
  {
    id: 'jazz',
    label: 'Jazz',
    subtitle: 'Velvet keys & brushed drums',
    query: 'nu jazz instrumental',
    audiusGenre: 'Jazz',
    accent: '#60A5FA',
  },
];

export const QUICK_SEARCHES = [
  'Interstellar Hans Zimmer',
  'Skyfall Adele',
  'Hello from the other side',
  'Dune soundtrack',
  'Bohemian Rhapsody',
  'Studio Ghibli piano',
  'Cornfield Chase',
  'Lofi beats',
];

export function formatDuration(ms: number): string {
  const totalSec = Math.max(0, Math.floor(ms / 1000));
  const min = Math.floor(totalSec / 60);
  const sec = totalSec % 60;
  return `${min}:${sec.toString().padStart(2, '0')}`;
}
