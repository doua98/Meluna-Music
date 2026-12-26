import { Disc3, Droplets, Gauge, SlidersHorizontal, Waves, Wind, X } from 'lucide-react';
import {
  AmbientPalette,
  EQ_LABELS,
  EQ_PRESETS,
  EqPreset,
  SoundscapeState,
  VIBE_PRESETS,
  VibePreset,
} from '../types';

interface Props {
  open: boolean;
  palette: AmbientPalette;
  soundscape: SoundscapeState;
  speed: number;
  preservesPitch: boolean;
  activeVibeId: string;
  eqGains: number[];
  bassBoost: number;
  activeEqPresetId: string;
  onClose: () => void;
  onSoundscapeChange: (next: SoundscapeState) => void;
  onApplyVibe: (preset: VibePreset) => void;
  onSpeedChange: (speed: number) => void;
  onTogglePreservePitch: () => void;
  onApplyEqPreset: (preset: EqPreset) => void;
  onEqBandChange: (index: number, value: number) => void;
  onBassBoostChange: (value: number) => void;
  onResetAll: () => void;
}

export function SonicLabModal({
  open,
  palette,
  soundscape,
  speed,
  preservesPitch,
  activeVibeId,
  eqGains,
  bassBoost,
  activeEqPresetId,
  onClose,
  onSoundscapeChange,
  onApplyVibe,
  onSpeedChange,
  onTogglePreservePitch,
  onApplyEqPreset,
  onEqBandChange,
  onBassBoostChange,
  onResetAll,
}: Props) {
  if (!open) return null;

  const activeCount = [soundscape.rain, soundscape.vinyl, soundscape.drone, soundscape.breeze].filter(
    (v) => v > 0.01
  ).length;

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/60 p-0 backdrop-blur-sm sm:items-center sm:p-4">
      <div className="glass-panel-strong max-h-[88vh] w-full max-w-xl overflow-y-auto rounded-t-3xl p-5 sm:rounded-3xl sm:p-6">
        <div className="mb-5 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div
              className="flex h-10 w-10 items-center justify-center rounded-full"
              style={{ background: `${palette.primary}33`, color: palette.primary }}
            >
              <SlidersHorizontal className="h-5 w-5" />
            </div>
            <div>
              <h2 className="font-display text-xl font-bold text-pearl">Sonic Lab</h2>
              <p className="text-xs text-slateMuted">Live Web Audio soundscapes, tempo, pitch &amp; EQ</p>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <button
              onClick={onResetAll}
              className="rounded-full px-3 py-1.5 text-xs font-semibold transition hover:bg-white/10"
              style={{ color: palette.secondary }}
            >
              Reset
            </button>
            <button
              onClick={onClose}
              aria-label="Close Sonic Lab"
              className="flex h-9 w-9 items-center justify-center rounded-full bg-white/10 text-pearl hover:bg-white/15"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        <div className="space-y-4">
          {/* 1. Ambient Soundscape Mixer */}
          <section className="glass-panel rounded-2xl p-4">
            <div className="mb-3 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Waves className="h-4 w-4" style={{ color: palette.secondary }} />
                <h3 className="text-sm font-semibold text-pearl">Ambient Soundscape</h3>
              </div>
              {activeCount > 0 && (
                <span className="font-display text-[11px] font-semibold" style={{ color: palette.secondary }}>
                  {activeCount} ON
                </span>
              )}
            </div>

            <div className="mb-4 flex flex-wrap gap-2">
              <PresetPill
                label="Rainy Night"
                active={soundscape.rain > 0.5 && soundscape.breeze > 0.2}
                accent={palette.secondary}
                onClick={() => onSoundscapeChange({ rain: 0.68, vinyl: 0.15, drone: 0, breeze: 0.38 })}
              />
              <PresetPill
                label="Vinyl Study"
                active={soundscape.vinyl > 0.45 && soundscape.rain > 0.2}
                accent={palette.tertiary}
                onClick={() => onSoundscapeChange({ rain: 0.32, vinyl: 0.65, drone: 0, breeze: 0 })}
              />
              <PresetPill
                label="Deep Space"
                active={soundscape.drone > 0.45}
                accent={palette.primary}
                onClick={() => onSoundscapeChange({ rain: 0, vinyl: 0, drone: 0.58, breeze: 0.35 })}
              />
              <PresetPill
                label="Off"
                active={activeCount === 0}
                accent="#A2ABC4"
                onClick={() => onSoundscapeChange({ rain: 0, vinyl: 0, drone: 0, breeze: 0 })}
              />
            </div>

            <div className="space-y-3">
              <SoundSlider
                icon={<Droplets className="h-4 w-4" />}
                label="Soft Rain"
                value={soundscape.rain}
                accent={palette.secondary}
                onChange={(v) => onSoundscapeChange({ ...soundscape, rain: v })}
              />
              <SoundSlider
                icon={<Disc3 className="h-4 w-4" />}
                label="Vinyl Warmth"
                value={soundscape.vinyl}
                accent={palette.tertiary}
                onChange={(v) => onSoundscapeChange({ ...soundscape, vinyl: v })}
              />
              <SoundSlider
                icon={<Waves className="h-4 w-4" />}
                label="Cosmic Drone"
                value={soundscape.drone}
                accent={palette.primary}
                onChange={(v) => onSoundscapeChange({ ...soundscape, drone: v })}
              />
              <SoundSlider
                icon={<Wind className="h-4 w-4" />}
                label="Night Breeze"
                value={soundscape.breeze}
                accent="#5EEAD4"
                onChange={(v) => onSoundscapeChange({ ...soundscape, breeze: v })}
              />
            </div>
          </section>

          {/* 2. Vibe, Tempo & Pitch */}
          <section className="glass-panel rounded-2xl p-4">
            <div className="mb-3 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Gauge className="h-4 w-4" style={{ color: palette.primary }} />
                <h3 className="text-sm font-semibold text-pearl">Vibe, Tempo &amp; Pitch</h3>
              </div>
              <button
                onClick={onTogglePreservePitch}
                className="rounded-full border border-white/15 bg-white/5 px-2.5 py-1 text-[11px] font-medium text-slateMuted hover:text-pearl"
              >
                {preservesPitch ? 'Pitch Locked' : 'Natural Tape Pitch'}
              </button>
            </div>

            <div className="mb-4 flex flex-wrap gap-2">
              {VIBE_PRESETS.map((vibe) => (
                <PresetPill
                  key={vibe.id}
                  label={vibe.label}
                  active={activeVibeId === vibe.id}
                  accent={palette.primary}
                  onClick={() => onApplyVibe(vibe)}
                />
              ))}
            </div>

            <div className="flex items-center gap-3">
              <span className="w-16 text-xs text-slateMuted">Speed</span>
              <input
                type="range"
                min={0.65}
                max={1.4}
                step={0.01}
                value={speed}
                onChange={(e) => onSpeedChange(Number(e.target.value))}
                className="gravity-slider flex-1"
              />
              <span className="w-11 text-right font-display text-xs font-semibold text-pearl">
                {speed.toFixed(2)}×
              </span>
            </div>
          </section>

          {/* 3. 5-Band EQ & Bass Boost */}
          <section className="glass-panel rounded-2xl p-4">
            <div className="mb-3 flex items-center gap-2">
              <SlidersHorizontal className="h-4 w-4" style={{ color: palette.tertiary }} />
              <h3 className="text-sm font-semibold text-pearl">5-Band Equalizer &amp; Bass Boost</h3>
            </div>

            <div className="mb-4 flex flex-wrap gap-2">
              {EQ_PRESETS.map((preset) => (
                <PresetPill
                  key={preset.id}
                  label={preset.label}
                  active={activeEqPresetId === preset.id}
                  accent={palette.tertiary}
                  onClick={() => onApplyEqPreset(preset)}
                />
              ))}
            </div>

            <div className="mb-3 flex items-center gap-3">
              <span className="w-20 text-xs text-slateMuted">Bass Boost</span>
              <input
                type="range"
                min={0}
                max={1}
                step={0.02}
                value={bassBoost}
                onChange={(e) => onBassBoostChange(Number(e.target.value))}
                className="gravity-slider flex-1"
              />
              <span className="w-10 text-right font-display text-xs text-pearl">
                {Math.round(bassBoost * 100)}%
              </span>
            </div>

            <div className="space-y-2">
              {EQ_LABELS.map((freq, idx) => (
                <div key={freq} className="flex items-center gap-3">
                  <span className="w-12 font-display text-[11px] text-slateMuted">{freq}</span>
                  <input
                    type="range"
                    min={-1}
                    max={1}
                    step={0.05}
                    value={eqGains[idx] ?? 0}
                    onChange={(e) => onEqBandChange(idx, Number(e.target.value))}
                    className="gravity-slider flex-1"
                  />
                  <span className="w-8 text-right font-display text-[11px] text-slateMuted">
                    {(eqGains[idx] ?? 0) >= 0 ? `+${Math.round((eqGains[idx] ?? 0) * 12)}` : Math.round((eqGains[idx] ?? 0) * 12)}
                  </span>
                </div>
              ))}
            </div>
          </section>
        </div>
      </div>
    </div>
  );
}

function PresetPill({
  label,
  active,
  accent,
  onClick,
}: {
  label: string;
  active: boolean;
  accent: string;
  onClick: () => void;
}) {
  return (
    <button
      onClick={onClick}
      className="rounded-full border px-3.5 py-1.5 text-xs font-semibold transition"
      style={{
        backgroundColor: active ? `${accent}36` : 'rgba(255,255,255,0.05)',
        borderColor: active ? `${accent}aa` : 'rgba(255,255,255,0.12)',
        color: active ? '#F5F7FD' : '#A2ABC4',
      }}
    >
      {label}
    </button>
  );
}

function SoundSlider({
  icon,
  label,
  value,
  accent,
  onChange,
}: {
  icon: React.ReactNode;
  label: string;
  value: number;
  accent: string;
  onChange: (v: number) => void;
}) {
  return (
    <div className="flex items-center gap-3">
      <span style={{ color: value > 0.01 ? accent : '#6B7490' }}>{icon}</span>
      <span className={`w-24 text-xs ${value > 0.01 ? 'text-pearl' : 'text-slateMuted'}`}>{label}</span>
      <input
        type="range"
        min={0}
        max={1}
        step={0.02}
        value={value}
        onChange={(e) => onChange(Number(e.target.value))}
        className="gravity-slider flex-1"
      />
      <span className="w-9 text-right font-display text-[11px] text-slateMuted">
        {Math.round(value * 100)}%
      </span>
    </div>
  );
}
