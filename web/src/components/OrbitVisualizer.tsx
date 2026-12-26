import React, { useEffect, useRef } from 'react';
import { Music } from 'lucide-react';
import { AmbientPalette, OrbitStyle, Track } from '../types';
import { audioEngine } from '../services/audioEngine';

interface Props {
  track: Track;
  palette: AmbientPalette;
  isPlaying: boolean;
  progress: number; // 0..1
  orbitStyle: OrbitStyle;
  speed: number;
  onToggleStyle: () => void;
}

export function OrbitVisualizer({
  track,
  palette,
  isPlaying,
  progress,
  orbitStyle,
  speed,
  onToggleStyle,
}: Props) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const rippleRef = useRef<{ x: number; y: number; started: number } | null>(null);
  const stateRef = useRef({ palette, isPlaying, progress, orbitStyle, speed });
  stateRef.current = { palette, isPlaying, progress, orbitStyle, speed };

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const freqData = new Uint8Array(64) as Uint8Array<ArrayBuffer>;
    let rafId = 0;
    let angle = 0;
    let lastTime = performance.now();

    const draw = (now: number) => {
      const dt = Math.min(0.05, (now - lastTime) / 1000);
      lastTime = now;

      const dpr = window.devicePixelRatio || 1;
      const rect = canvas.getBoundingClientRect();
      if (canvas.width !== Math.round(rect.width * dpr) || canvas.height !== Math.round(rect.height * dpr)) {
        canvas.width = Math.round(rect.width * dpr);
        canvas.height = Math.round(rect.height * dpr);
      }

      const w = canvas.width;
      const h = canvas.height;
      const cx = w / 2;
      const cy = h / 2;
      const maxR = Math.min(w, h) * 0.45;
      const s = stateRef.current;

      angle += dt * (s.isPlaying ? 0.55 : 0.16) * Math.max(0.6, Math.min(1.5, s.speed));

      ctx.clearRect(0, 0, w, h);

      // Ambient halo
      const halo = ctx.createRadialGradient(cx, cy, maxR * 0.2, cx, cy, maxR * 1.12);
      halo.addColorStop(0, `${s.palette.primary}55`);
      halo.addColorStop(0.55, `${s.palette.secondary}20`);
      halo.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = halo;
      ctx.beginPath();
      ctx.arc(cx, cy, maxR * 1.12, 0, Math.PI * 2);
      ctx.fill();

      if (s.orbitStyle === 'rings') {
        // Expanding pulse rings
        for (let i = 0; i < 2; i++) {
          const t = ((now / 2800) + i * 0.5) % 1;
          ctx.strokeStyle = `${s.palette.primary}${Math.round((1 - t) * (s.isPlaying ? 72 : 26))
            .toString(16)
            .padStart(2, '0')}`;
          ctx.lineWidth = Math.max(1, (2.2 - t * 1.1) * dpr);
          ctx.beginPath();
          ctx.arc(cx, cy, maxR * (0.44 + t * 0.54), 0, Math.PI * 2);
          ctx.stroke();
        }

        // Three tilted elliptical orbital rings with glowing moons
        const tilts = [-0.42, 0.48, 1.32];
        const rxFactors = [0.96, 0.84, 0.72];
        const ryFactors = [0.35, 0.42, 0.27];
        const colors = [s.palette.primary, s.palette.secondary, s.palette.tertiary];

        tilts.forEach((tilt, idx) => {
          const rx = maxR * rxFactors[idx];
          const ry = maxR * ryFactors[idx];
          ctx.save();
          ctx.translate(cx, cy);
          ctx.rotate(tilt);

          ctx.strokeStyle = `${colors[idx]}99`;
          ctx.lineWidth = 1.6 * dpr;
          ctx.beginPath();
          ctx.ellipse(0, 0, rx, ry, 0, 0, Math.PI * 2);
          ctx.stroke();

          const a = angle * (idx % 2 === 0 ? 1 : -1.15) + idx * 2.1;
          const mx = rx * Math.cos(a);
          const my = ry * Math.sin(a);
          ctx.fillStyle = `${colors[idx]}55`;
          ctx.beginPath();
          ctx.arc(mx, my, 10 * dpr, 0, Math.PI * 2);
          ctx.fill();
          ctx.fillStyle = '#F5F7FD';
          ctx.beginPath();
          ctx.arc(mx, my, 3.6 * dpr, 0, Math.PI * 2);
          ctx.fill();

          ctx.restore();
        });
      } else {
        // Live Web Audio AnalyserNode circular harmonic spectrum
        const hasRealAudio = s.isPlaying && audioEngine.getFrequencyData(freqData);
        const bars = 48;
        const baseR = maxR * 0.55;
        const maxBar = maxR * 0.38;

        for (let i = 0; i < bars; i++) {
          const theta = (i / bars) * Math.PI * 2 - Math.PI / 2;
          let energy: number;
          if (hasRealAudio) {
            energy = Math.max(0.14, freqData[i % freqData.length] / 255);
          } else if (s.isPlaying) {
            energy =
              0.24 +
              0.36 * (0.5 + 0.5 * Math.sin(theta * 3 + angle * 2.4)) +
              0.22 * (0.5 + 0.5 * Math.cos(theta * 7 - angle * 3.1));
          } else {
            energy = 0.16 + 0.1 * (0.5 + 0.5 * Math.sin(theta * 3 + angle));
          }
          const len = maxBar * energy;
          const x1 = cx + Math.cos(theta) * baseR;
          const y1 = cy + Math.sin(theta) * baseR;
          const x2 = cx + Math.cos(theta) * (baseR + len);
          const y2 = cy + Math.sin(theta) * (baseR + len);

          ctx.strokeStyle =
            i % 3 === 0 ? s.palette.primary : i % 3 === 1 ? s.palette.secondary : s.palette.tertiary;
          ctx.lineWidth = 3.2 * dpr;
          ctx.lineCap = 'round';
          ctx.beginPath();
          ctx.moveTo(x1, y1);
          ctx.lineTo(x2, y2);
          ctx.stroke();
        }
      }

      // Progress ring around album core
      const pR = maxR * 0.49;
      ctx.strokeStyle = 'rgba(255,255,255,0.14)';
      ctx.lineWidth = 3 * dpr;
      ctx.beginPath();
      ctx.arc(cx, cy, pR, 0, Math.PI * 2);
      ctx.stroke();

      ctx.strokeStyle = s.palette.primary;
      ctx.lineWidth = 3.6 * dpr;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.arc(cx, cy, pR, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * Math.max(0, Math.min(1, s.progress)));
      ctx.stroke();

      // Interactive tap ripple
      if (rippleRef.current) {
        const age = (now - rippleRef.current.started) / 1400;
        if (age < 1) {
          ctx.strokeStyle = `rgba(245,247,253,${(1 - age) * 0.42})`;
          ctx.lineWidth = 2 * dpr;
          ctx.beginPath();
          ctx.arc(rippleRef.current.x * dpr, rippleRef.current.y * dpr, (18 + age * 120) * dpr, 0, Math.PI * 2);
          ctx.stroke();
        } else {
          rippleRef.current = null;
        }
      }

      // Starlight particles
      for (let p = 0; p < 14; p++) {
        const a = angle * (0.35 + (p % 4) * 0.16) + p * 0.47;
        const dist = maxR * (0.58 + (p % 5) * 0.085);
        const px = cx + Math.cos(a) * dist;
        const py = cy + Math.sin(a) * dist;
        ctx.fillStyle = `rgba(245,247,253,${0.25 + 0.4 * (0.5 + 0.5 * Math.sin(a * 2))})`;
        ctx.beginPath();
        ctx.arc(px, py, (1.4 + (p % 3) * 0.7) * dpr, 0, Math.PI * 2);
        ctx.fill();
      }

      rafId = requestAnimationFrame(draw);
    };

    rafId = requestAnimationFrame(draw);
    return () => cancelAnimationFrame(rafId);
  }, []);

  const handlePointerDown = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const rect = e.currentTarget.getBoundingClientRect();
    rippleRef.current = { x: e.clientX - rect.left, y: e.clientY - rect.top, started: performance.now() };
  };

  return (
    <div className="flex flex-col items-center gap-3">
      <div className="relative aspect-square w-full max-w-[320px]">
        <canvas
          ref={canvasRef}
          onPointerDown={handlePointerDown}
          className="h-full w-full cursor-pointer"
        />
        <div
          className="pointer-events-none absolute left-1/2 top-1/2 flex h-[126px] w-[126px] -translate-x-1/2 -translate-y-1/2 items-center justify-center overflow-hidden rounded-full border border-white/20 shadow-2xl"
          style={{
            background: `linear-gradient(135deg, ${palette.primary}80, ${palette.secondary}55)`,
          }}
        >
          {track.artworkUrl ? (
            <img src={track.artworkUrl} alt={track.title} className="h-full w-full object-cover" />
          ) : (
            <Music className="h-10 w-10 text-pearl/85" />
          )}
        </div>
      </div>

      <button
        onClick={onToggleStyle}
        className="rounded-full border border-white/15 bg-white/10 px-4 py-1.5 text-xs font-medium text-pearl/90 transition hover:bg-white/15"
      >
        {orbitStyle === 'rings' ? 'Rings · Switch to Spectrum' : 'Spectrum · Switch to Rings'}
      </button>
    </div>
  );
}
