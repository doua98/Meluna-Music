import { LyricMoment, PlayHistoryEntry, Playlist, Track } from '../types';

const KEYS = {
  favorites: 'gravity_music_favorites_v1',
  playlists: 'gravity_music_playlists_v1',
  moments: 'gravity_music_moments_v1',
  history: 'gravity_music_history_v1',
};

function loadJson<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : fallback;
  } catch {
    return fallback;
  }
}

function saveJson<T>(key: string, value: T) {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // Quota exceeded or private mode — ignore cleanly
  }
}

export const Storage = {
  loadFavorites: (): Track[] => loadJson<Track[]>(KEYS.favorites, []),
  saveFavorites: (tracks: Track[]) => saveJson(KEYS.favorites, tracks),

  loadPlaylists: (): Playlist[] => loadJson<Playlist[]>(KEYS.playlists, []),
  savePlaylists: (playlists: Playlist[]) => saveJson(KEYS.playlists, playlists),

  loadMoments: (): LyricMoment[] => loadJson<LyricMoment[]>(KEYS.moments, []),
  saveMoments: (moments: LyricMoment[]) => saveJson(KEYS.moments, moments),

  loadHistory: (): PlayHistoryEntry[] => loadJson<PlayHistoryEntry[]>(KEYS.history, []),
  saveHistory: (entries: PlayHistoryEntry[]) => saveJson(KEYS.history, entries.slice(0, 200)),
};
