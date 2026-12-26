import { AmbientPalette, DEFAULT_PALETTE, Track } from '../types';

const cache = new Map<string, AmbientPalette>();

function rgbToHsv(r: number, g: number, b: number): [number, number, number] {
  const rn = r / 255;
  const gn = g / 255;
  const bn = b / 255;
  const max = Math.max(rn, gn, bn);
  const min = Math.min(rn, gn, bn);
  const d = max - min;
  let h = 0;
  if (d !== 0) {
    if (max === rn) h = ((gn - bn) / d) % 6;
    else if (max === gn) h = (bn - rn) / d + 2;
    else h = (rn - gn) / d + 4;
    h *= 60;
    if (h < 0) h += 360;
  }
  const s = max === 0 ? 0 : d / max;
  return [h, s, max];
}

function hsvToHex(h: number, s: number, v: number): string {
  const c = v * s;
  const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
  const m = v - c;
  let rn = 0, gn = 0, bn = 0;
  if (h < 60) [rn, gn, bn] = [c, x, 0];
  else if (h < 120) [rn, gn, bn] = [x, c, 0];
  else if (h < 180) [rn, gn, bn] = [0, c, x];
  else if (h < 240) [rn, gn, bn] = [0, x, c];
  else if (h < 300) [rn, gn, bn] = [x, 0, c];
  else [rn, gn, bn] = [c, 0, x];

  const toHex = (n: number) => Math.round((n + m) * 255).toString(16).padStart(2, '0');
  return `#${toHex(rn)}${toHex(gn)}${toHex(bn)}`;
}

function fallbackForId(id: string): AmbientPalette {
  const palettes: AmbientPalette[] = [
    DEFAULT_PALETTE,
    { primary: '#5EEAD4', secondary: '#60A5FA', tertiary: '#A78BFA', deepGlow: '#0E2933' },
    { primary: '#F472B6', secondary: '#A78BFA', tertiary: '#38BDF8', deepGlow: '#2B122A' },
    { primary: '#FBBF24', secondary: '#FB7185', tertiary: '#C084FC', deepGlow: '#2E1E12' },
  ];
  let hash = 0;
  for (let i = 0; i < id.length; i++) hash = (hash * 31 + id.charCodeAt(i)) | 0;
  return palettes[Math.abs(hash) % palettes.length];
}

export async function extractAmbientPalette(track: Track): Promise<AmbientPalette> {
  const cached = cache.get(track.id);
  if (cached) return cached;
  if (!track.artworkUrl) {
    const fb = fallbackForId(track.id);
    cache.set(track.id, fb);
    return fb;
  }

  return new Promise((resolve) => {
    const img = new Image();
    img.crossOrigin = 'anonymous';
    img.onload = () => {
      try {
        const size = 24;
        const canvas = document.createElement('canvas');
        canvas.width = size;
        canvas.height = size;
        const ctx = canvas.getContext('2d');
        if (!ctx) throw new Error('no ctx');
        ctx.drawImage(img, 0, 0, size, size);
        const data = ctx.getImageData(0, 0, size, size).data;

        const weights = new Float32Array(12);
        const hues = new Float32Array(12);
        const sats = new Float32Array(12);

        for (let i = 0; i < data.length; i += 4) {
          if (data[i + 3] < 128) continue;
          const [h, s, v] = rgbToHsv(data[i], data[i + 1], data[i + 2]);
          if (v < 0.14) continue;
          const bucket = Math.min(11, Math.floor(h / 30));
          const w = 0.2 + s * 1.8 + (v >= 0.3 && v <= 0.92 ? 0.8 : 0.1);
          weights[bucket] += w;
          hues[bucket] += h * w;
          sats[bucket] += s * w;
        }

        const ranked = Array.from({ length: 12 }, (_, i) => i)
          .filter((i) => weights[i] > 0.5)
          .sort((a, b) => weights[b] - weights[a]);

        if (ranked.length === 0) {
          const fb = fallbackForId(track.id);
          cache.set(track.id, fb);
          resolve(fb);
          return;
        }

        const pBucket = ranked[0];
        const sBucket =
          ranked.slice(1).find((b) => Math.abs(b - pBucket) >= 2 && Math.abs(b - pBucket) <= 10) ??
          (pBucket + 3) % 12;

        const baseHue = (hues[pBucket] / weights[pBucket]) % 360;
        const baseSat = Math.max(0.45, Math.min(0.78, sats[pBucket] / weights[pBucket]));
        const secHue =
          weights[sBucket] > 0.5 ? (hues[sBucket] / weights[sBucket]) % 360 : (baseHue + 52) % 360;

        const palette: AmbientPalette = {
          primary: hsvToHex(baseHue, baseSat, 0.88),
          secondary: hsvToHex(secHue, Math.max(0.42, baseSat * 0.92), 0.84),
          tertiary: hsvToHex((baseHue + 310) % 360, 0.58, 0.84),
          deepGlow: hsvToHex(baseHue, 0.62, 0.24),
        };
        cache.set(track.id, palette);
        resolve(palette);
      } catch {
        const fb = fallbackForId(track.id);
        cache.set(track.id, fb);
        resolve(fb);
      }
    };
    img.onerror = () => {
      const fb = fallbackForId(track.id);
      cache.set(track.id, fb);
      resolve(fb);
    };
    img.src = track.artworkUrl as string;
  });
}
