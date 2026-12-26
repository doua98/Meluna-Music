import { LyricLine, LyricsData, MoodMix, SearchFilter, Track } from '../types';

const AUDIUS_BASE = 'https://api.audius.co/v1';
const AUDIUS_APP = 'GravityMusicWeb';
const lyricsCache = new Map<string, LyricsData>();

const LRC_REGEX = /^\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)$/;

export function parseSyncedLrc(raw: string): LyricLine[] {
  const out: LyricLine[] = [];
  for (const line of raw.split(/\r?\n/)) {
    const match = LRC_REGEX.exec(line.trim());
    if (!match) continue;
    const min = Number(match[1]) || 0;
    const sec = Number(match[2]) || 0;
    const frac = match[3] || '';
    const fracMs =
      frac.length === 0 ? 0 : frac.length === 1 ? Number(frac) * 100 : frac.length === 2 ? Number(frac) * 10 : Number(frac.slice(0, 3));
    const text = (match[4] || '').trim();
    if (text) out.push({ timeMs: min * 60_000 + sec * 1_000 + fracMs, text });
  }
  return out.sort((a, b) => a.timeMs - b.timeMs);
}

export function parsePlainLyrics(raw: string): LyricLine[] {
  return raw
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter(Boolean)
    .map((text, idx) => ({ timeMs: idx * 3500, text }));
}

interface AudiusRawTrack {
  id?: string;
  title?: string;
  duration?: number;
  genre?: string;
  mood?: string;
  is_stream_gated?: boolean;
  is_available?: boolean;
  artwork?: { '150x150'?: string; '480x480'?: string; '1000x1000'?: string };
  user?: { name?: string; handle?: string };
}

interface ItunesRawTrack {
  trackId?: number;
  trackName?: string;
  artistName?: string;
  collectionName?: string;
  artworkUrl100?: string;
  previewUrl?: string;
  trackTimeMillis?: number;
  primaryGenreName?: string;
}

interface LrclibRawHit {
  trackName?: string;
  artistName?: string;
  albumName?: string;
  syncedLyrics?: string;
  plainLyrics?: string;
  instrumental?: boolean;
}

function mapAudius(dto: AudiusRawTrack): Track | null {
  if (!dto.id || !dto.title || dto.is_stream_gated || dto.is_available === false) return null;
  if ((dto.duration ?? 0) < 15) return null;
  const genre = dto.genre || 'Music';
  const isOst = /soundtrack|theme|ost|score/i.test(`${genre} ${dto.title}`);
  return {
    id: `audius_${dto.id}`,
    title: dto.title,
    artist: dto.user?.name || dto.user?.handle || 'Audius Artist',
    album: dto.mood || genre,
    artworkUrl: dto.artwork?.['1000x1000'] || dto.artwork?.['480x480'] || dto.artwork?.['150x150'] || null,
    audioUri: `${AUDIUS_BASE}/tracks/${dto.id}/stream?app_name=${AUDIUS_APP}`,
    durationMs: (dto.duration ?? 180) * 1000,
    genre,
    isLocal: false,
    isPreviewOnly: false,
    isSoundtrack: isOst,
    source: 'audius',
  };
}

function mapItunes(dto: ItunesRawTrack): Track | null {
  if (!dto.trackId || !dto.trackName || !dto.previewUrl) return null;
  const album = dto.collectionName || 'Single';
  const genre = dto.primaryGenreName || 'Music';
  const isOst = /soundtrack|motion picture|original|score|ost/i.test(`${genre} ${album}`);
  return {
    id: `itunes_${dto.trackId}`,
    title: dto.trackName,
    artist: dto.artistName || 'Unknown Artist',
    album,
    artworkUrl: dto.artworkUrl100?.replace('100x100bb', '600x600bb') || null,
    audioUri: dto.previewUrl,
    durationMs: dto.trackTimeMillis || 30_000,
    genre,
    isLocal: false,
    isPreviewOnly: true,
    isSoundtrack: isOst,
    source: 'itunes',
  };
}

function normalizeKey(title: string, artist: string): string {
  const t = title.toLowerCase().replace(/\([^)]*\)|\[[^\]]*]/g, '').replace(/[^a-z0-9]/g, '');
  const a = artist.toLowerCase().split(/[,&]|feat|ft\./)[0].replace(/[^a-z0-9]/g, '');
  return `${t}_${a}`;
}

function isSameSong(t1: string, a1: string, t2: string, a2: string): boolean {
  const k1 = normalizeKey(t1, a1);
  const k2 = normalizeKey(t2, a2);
  if (k1 === k2 && k1.length > 3) return true;
  const nt1 = t1.toLowerCase().replace(/[^a-z0-9]/g, '');
  const nt2 = t2.toLowerCase().replace(/[^a-z0-9]/g, '');
  const na1 = a1.toLowerCase().replace(/[^a-z0-9]/g, '');
  const na2 = a2.toLowerCase().replace(/[^a-z0-9]/g, '');
  return nt1.length >= 3 && nt1 === nt2 && (na1.includes(na2) || na2.includes(na1));
}

function findBestSnippet(hit: LrclibRawHit, tokens: string[]): string | null {
  if (tokens.length === 0) return null;
  const lines = hit.syncedLyrics
    ? parseSyncedLrc(hit.syncedLyrics).map((l) => l.text)
    : hit.plainLyrics?.split(/\r?\n/).map((l) => l.trim()) || [];
  let best: string | null = null;
  let bestHits = 0;
  for (const line of lines) {
    if (line.length < 4) continue;
    const lower = line.toLowerCase();
    const count = tokens.filter((t) => lower.includes(t)).length;
    if (count > bestHits) {
      bestHits = count;
      best = line;
    }
  }
  return bestHits >= 1 ? best : null;
}

function cacheLyricsDto(trackId: string, hit: LrclibRawHit) {
  if (hit.syncedLyrics) {
    const lines = parseSyncedLrc(hit.syncedLyrics);
    if (lines.length > 0) {
      lyricsCache.set(trackId, { trackId, lines, isSynced: true, plainText: hit.plainLyrics });
      return;
    }
  }
  if (hit.plainLyrics) {
    const lines = parsePlainLyrics(hit.plainLyrics);
    if (lines.length > 0) {
      lyricsCache.set(trackId, { trackId, lines, isSynced: false, plainText: hit.plainLyrics });
    }
  }
}

async function fetchJsonSafe<T>(url: string, fallback: T): Promise<T> {
  try {
    const res = await fetch(url);
    if (!res.ok) return fallback;
    return (await res.json()) as T;
  } catch {
    return fallback;
  }
}

function parseArchiveLengthMs(raw: unknown): number {
  const s = String(raw ?? '').trim();
  if (!s) return 180_000;
  if (s.includes(':')) {
    const parts = s.split(':').map((p) => Number(p) || 0);
    if (parts.length === 2) return (parts[0] * 60 + parts[1]) * 1000;
    if (parts.length === 3) return (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000;
  }
  const n = Number(s);
  return Number.isFinite(n) && n > 0 ? n * 1000 : 180_000;
}

async function searchInternetArchive(query: string, limit = 5): Promise<Track[]> {
  const q = encodeURIComponent(`mediatype:audio AND format:MP3 AND (${query.replace(/"/g, '')})`);
  const url = `https://archive.org/advancedsearch.php?q=${q}&fl[]=identifier&fl[]=title&fl[]=creator&rows=${limit}&output=json`;
  const data = await fetchJsonSafe<{
    response?: { docs?: Array<{ identifier?: string; title?: string | string[]; creator?: string | string[] }> };
  }>(url, {});
  const docs = data.response?.docs || [];
  const resolved = await Promise.all(
    docs.map(async (doc): Promise<Track | null> => {
      if (!doc.identifier) return null;
      const meta = await fetchJsonSafe<{
        files?: Array<{ name?: string; format?: string; title?: string; artist?: string; creator?: string; length?: string }>;
      }>(`https://archive.org/metadata/${doc.identifier}`, {});
      const mp3 = meta.files?.find((f) => f.name?.toLowerCase().endsWith('.mp3'));
      if (!mp3?.name) return null;
      const fallbackTitle = Array.isArray(doc.title) ? doc.title[0] : doc.title || doc.identifier;
      const fallbackArtist = Array.isArray(doc.creator) ? doc.creator[0] : doc.creator || 'Internet Archive';
      const title = (mp3.title || fallbackTitle || doc.identifier).slice(0, 120);
      const isOst = /soundtrack|score|theme|ost/i.test(title);
      return {
        id: `archive_${doc.identifier}_${mp3.name}`,
        title,
        artist: (mp3.artist || mp3.creator || fallbackArtist || 'Internet Archive').slice(0, 80),
        album: 'Internet Archive · Full Audio',
        artworkUrl: `https://archive.org/services/img/${doc.identifier}`,
        audioUri: `https://archive.org/download/${doc.identifier}/${encodeURIComponent(mp3.name).replace(/\+/g, '%20')}`,
        durationMs: parseArchiveLengthMs(mp3.length),
        genre: isOst ? 'Soundtrack' : 'Archive',
        isLocal: false,
        isPreviewOnly: false,
        isSoundtrack: isOst,
        source: 'archive',
      };
    })
  );
  return resolved.filter((t): t is Track => t !== null);
}

export async function loadMoodTracks(mood: MoodMix): Promise<Track[]> {
  const genreParam = mood.audiusGenre ? `&genre=${encodeURIComponent(mood.audiusGenre)}` : '';
  const data = await fetchJsonSafe<{ data?: AudiusRawTrack[] }>(
    `${AUDIUS_BASE}/tracks/trending?time=week&limit=24&app_name=${AUDIUS_APP}${genreParam}`,
    {}
  );
  let tracks = (data.data || []).map(mapAudius).filter((t): t is Track => t !== null);
  if (tracks.length < 4) {
    const fallback = await fetchJsonSafe<{ data?: AudiusRawTrack[] }>(
      `${AUDIUS_BASE}/tracks/search?query=${encodeURIComponent(mood.query)}&limit=24&app_name=${AUDIUS_APP}`,
      {}
    );
    const more = (fallback.data || []).map(mapAudius).filter((t): t is Track => t !== null);
    tracks = [...tracks, ...more].filter((t, i, arr) => arr.findIndex((x) => x.id === t.id) === i);
  }
  return tracks;
}

export async function searchUnified(
  query: string,
  filter: SearchFilter,
  hidePreviews: boolean
): Promise<Track[]> {
  const clean = query.trim();
  if (!clean) return [];
  const tokens = clean.toLowerCase().split(/\s+/).filter((t) => t.length >= 2);
  const itunesTerm =
    filter === 'soundtracks' && !/soundtrack|ost|score/i.test(clean) ? `${clean} soundtrack` : clean;

  const [audiusRes, itunesRes, archiveTracks, lyricsRes] = await Promise.all([
    fetchJsonSafe<{ data?: AudiusRawTrack[] }>(
      `${AUDIUS_BASE}/tracks/search?query=${encodeURIComponent(
        filter === 'soundtracks' ? `${clean} soundtrack` : clean
      )}&limit=20&app_name=${AUDIUS_APP}`,
      {}
    ),
    filter === 'full' || hidePreviews
      ? Promise.resolve({ results: [] as ItunesRawTrack[] })
      : fetchJsonSafe<{ results?: ItunesRawTrack[] }>(
          `https://itunes.apple.com/search?term=${encodeURIComponent(itunesTerm)}&entity=song&media=music&limit=24`,
          {}
        ),
    searchInternetArchive(filter === 'soundtracks' ? `${clean} soundtrack OR score` : clean, 5),
    filter === 'full' && hidePreviews
      ? Promise.resolve([] as LrclibRawHit[])
      : fetchJsonSafe<LrclibRawHit[]>(
          `https://lrclib.net/api/search?q=${encodeURIComponent(clean)}`,
          []
        ),
  ]);

  const audiusTracks = (audiusRes.data || []).map(mapAudius).filter((t): t is Track => t !== null);
  const itunesTracks = (itunesRes.results || []).map(mapItunes).filter((t): t is Track => t !== null);

  const snippetByKey = new Map<string, string>();
  const uniqueHits: LrclibRawHit[] = [];
  const seenKeys = new Set<string>();
  for (const hit of lyricsRes) {
    if (!hit.trackName || !hit.artistName) continue;
    const key = normalizeKey(hit.trackName, hit.artistName);
    if (seenKeys.has(key)) continue;
    seenKeys.add(key);
    uniqueHits.push(hit);
    const snippet = findBestSnippet(hit, tokens);
    if (snippet) snippetByKey.set(key, snippet);
    if (uniqueHits.length >= 10) break;
  }

  // Resolve top lyric hits to playable tracks (Audius first, iTunes fallback)
  const resolvedLyrics = (
    await Promise.all(
      uniqueHits.slice(0, filter === 'lyrics' ? 6 : 4).map(async (hit): Promise<Track | null> => {
        const title = hit.trackName!;
        const artist = hit.artistName!;
        const key = normalizeKey(title, artist);
        const snippet = snippetByKey.get(key) || null;
        const directA = audiusTracks.find((t) => isSameSong(t.title, t.artist, title, artist));
        if (directA) {
          cacheLyricsDto(directA.id, hit);
          return { ...directA, matchedLyricSnippet: snippet };
        }
        const directI = itunesTracks.find((t) => isSameSong(t.title, t.artist, title, artist));
        if (directI) {
          cacheLyricsDto(directI.id, hit);
          return { ...directI, matchedLyricSnippet: snippet };
        }
        if (filter !== 'full' && !hidePreviews) {
          const iRes = await fetchJsonSafe<{ results?: ItunesRawTrack[] }>(
            `https://itunes.apple.com/search?term=${encodeURIComponent(`${title} ${artist}`)}&entity=song&limit=4`,
            {}
          );
          const match = (iRes.results || []).map(mapItunes).filter((t): t is Track => t !== null)[0];
          if (match) {
            cacheLyricsDto(match.id, hit);
            return { ...match, matchedLyricSnippet: snippet };
          }
        }
        return null;
      })
    )
  ).filter((t): t is Track => t !== null);

  const merged = new Map<string, Track>();
  const register = (track: Track) => {
    const key = normalizeKey(track.title, track.artist);
    const existing = merged.get(key);
    if (!existing) {
      merged.set(key, track);
    } else {
      const preferNew = existing.isPreviewOnly && !track.isPreviewOnly;
      const win = preferNew ? track : existing;
      const lose = preferNew ? existing : track;
      merged.set(key, {
        ...win,
        matchedLyricSnippet: win.matchedLyricSnippet || lose.matchedLyricSnippet || null,
        artworkUrl: win.artworkUrl || lose.artworkUrl,
        isSoundtrack: win.isSoundtrack || lose.isSoundtrack,
      });
    }
  };

  resolvedLyrics.forEach(register);
  audiusTracks.forEach((t) => register({ ...t, matchedLyricSnippet: snippetByKey.get(normalizeKey(t.title, t.artist)) || null }));
  archiveTracks.forEach(register);
  itunesTracks.forEach((t) => register({ ...t, matchedLyricSnippet: snippetByKey.get(normalizeKey(t.title, t.artist)) || null }));

  const filtered = Array.from(merged.values()).filter((t) => {
    if (hidePreviews && t.isPreviewOnly) return false;
    if (filter === 'lyrics') return !!t.matchedLyricSnippet || tokens.some((tok) => t.title.toLowerCase().includes(tok) || t.artist.toLowerCase().includes(tok));
    if (filter === 'soundtracks') return t.isSoundtrack || /soundtrack|motion picture|original|score|theme/i.test(`${t.genre} ${t.album} ${t.title}`);
    if (filter === 'full') return !t.isPreviewOnly;
    return true;
  });

  const joined = tokens.join(' ');
  return filtered.sort((a, b) => {
    const score = (tr: Track) => {
      let s = 0;
      const tl = tr.title.toLowerCase();
      const al = tr.artist.toLowerCase();
      if (tl === joined) s += 120;
      else if (tl.includes(joined)) s += 65;
      if (al.includes(joined)) s += 45;
      for (const tok of tokens) {
        if (tl.includes(tok)) s += 18;
        if (al.includes(tok)) s += 14;
      }
      if (tr.matchedLyricSnippet) s += filter === 'lyrics' ? 95 : 55;
      if (tr.isSoundtrack && filter === 'soundtracks') s += 60;
      if (!tr.isPreviewOnly) s += 24;
      return s;
    };
    return score(b) - score(a);
  });
}

export async function fetchTrackLyrics(track: Track): Promise<LyricsData> {
  const cached = lyricsCache.get(track.id);
  if (cached) return cached;

  const cleanTitle = track.title.replace(/\s*\([^)]*(feat\.|ft\.|Remix|Deluxe|Remaster)[^)]*\)/gi, '').trim();
  const cleanArtist = track.artist.split(/[,&]/)[0].trim();
  const hits = await fetchJsonSafe<LrclibRawHit[]>(
    `https://lrclib.net/api/search?track_name=${encodeURIComponent(cleanTitle)}&artist_name=${encodeURIComponent(cleanArtist)}`,
    []
  );

  const synced = hits.find((h) => h.syncedLyrics && h.syncedLyrics.trim().length > 0);
  if (synced) {
    const lines = parseSyncedLrc(synced.syncedLyrics!);
    if (lines.length > 0) {
      const data: LyricsData = { trackId: track.id, lines, isSynced: true, plainText: synced.plainLyrics };
      lyricsCache.set(track.id, data);
      return data;
    }
  }
  const plain = hits.find((h) => h.plainLyrics && h.plainLyrics.trim().length > 0);
  if (plain) {
    const lines = parsePlainLyrics(plain.plainLyrics!);
    if (lines.length > 0) {
      const data: LyricsData = { trackId: track.id, lines, isSynced: false, plainText: plain.plainLyrics };
      lyricsCache.set(track.id, data);
      return data;
    }
  }
  if (hits.some((h) => h.instrumental)) {
    return {
      trackId: track.id,
      lines: [{ timeMs: 0, text: 'Instrumental track · Layer Rain or Cosmic Drone in Sonic Lab' }],
      isSynced: false,
    };
  }
  return { trackId: track.id, lines: [], isSynced: false };
}
