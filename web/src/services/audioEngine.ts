import { SoundscapeState } from '../types';

const EQ_FREQS = [60, 230, 910, 3600, 14000];

/**
 * Web Audio API engine powering:
 * - 5-band peaking EQ + low-shelf Bass Boost
 * - Real-time AnalyserNode frequency data for the Spectrum visualizer
 * - Procedural Soundscape Mixer (Soft Rain, Vinyl Warmth, Cosmic Drone, Night Breeze)
 */
export class GravityWebAudioEngine {
  private ctx: AudioContext | null = null;
  private sourceNode: MediaElementAudioSourceNode | null = null;
  private eqFilters: BiquadFilterNode[] = [];
  private bassFilter: BiquadFilterNode | null = null;
  private analyser: AnalyserNode | null = null;
  private connectedElement: HTMLAudioElement | null = null;

  // Soundscape gain nodes
  private rainGain: GainNode | null = null;
  private vinylGain: GainNode | null = null;
  private droneGain: GainNode | null = null;
  private breezeGain: GainNode | null = null;
  private soundscapesInitialized = false;

  private ensureContext(): AudioContext {
    if (!this.ctx) {
      const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      this.ctx = new AudioCtx();
    }
    if (this.ctx.state === 'suspended') {
      void this.ctx.resume();
    }
    return this.ctx;
  }

  public connectMediaElement(audio: HTMLAudioElement) {
    if (this.connectedElement === audio) {
      if (this.ctx && this.ctx.state === 'suspended') void this.ctx.resume();
      return;
    }
    try {
      const ctx = this.ensureContext();
      this.sourceNode = ctx.createMediaElementSource(audio);
      this.connectedElement = audio;

      this.bassFilter = ctx.createBiquadFilter();
      this.bassFilter.type = 'lowshelf';
      this.bassFilter.frequency.value = 110;
      this.bassFilter.gain.value = 0;

      this.eqFilters = EQ_FREQS.map((freq, idx) => {
        const f = ctx.createBiquadFilter();
        f.type = idx === 0 ? 'lowshelf' : idx === EQ_FREQS.length - 1 ? 'highshelf' : 'peaking';
        f.frequency.value = freq;
        f.Q.value = 1.1;
        f.gain.value = 0;
        return f;
      });

      this.analyser = ctx.createAnalyser();
      this.analyser.fftSize = 128;
      this.analyser.smoothingTimeConstant = 0.82;

      let node: AudioNode = this.sourceNode;
      node.connect(this.bassFilter);
      node = this.bassFilter;
      for (const f of this.eqFilters) {
        node.connect(f);
        node = f;
      }
      node.connect(this.analyser);
      this.analyser.connect(ctx.destination);
    } catch {
      // Cross-origin streams without CORS still play smoothly via native HTMLAudioElement
    }
  }

  public setEq(gains: number[], bassBoost: number) {
    if (this.bassFilter && this.ctx) {
      this.bassFilter.gain.setTargetAtTime(bassBoost * 11, this.ctx.currentTime, 0.04);
    }
    this.eqFilters.forEach((f, idx) => {
      if (!this.ctx) return;
      const val = (gains[idx] ?? 0) * 12;
      f.gain.setTargetAtTime(val, this.ctx.currentTime, 0.04);
    });
  }

  public getFrequencyData(target: Uint8Array<ArrayBuffer>): boolean {
    if (!this.analyser) return false;
    this.analyser.getByteFrequencyData(target);
    return target.some((v) => v > 4);
  }

  private ensureSoundscapes() {
    if (this.soundscapesInitialized) return;
    const ctx = this.ensureContext();
    this.soundscapesInitialized = true;

    // Shared 4-second white/pinkish noise buffer
    const bufLen = ctx.sampleRate * 4;
    const noiseBuf = ctx.createBuffer(1, bufLen, ctx.sampleRate);
    const out = noiseBuf.getChannelData(0);
    let b0 = 0, b1 = 0, b2 = 0;
    for (let i = 0; i < bufLen; i++) {
      const white = Math.random() * 2 - 1;
      b0 = 0.997 * b0 + white * 0.029;
      b1 = 0.985 * b1 + white * 0.032;
      b2 = 0.950 * b2 + white * 0.048;
      out[i] = (b0 + b1 + b2 + white * 0.18) * 0.55;
    }

    // 1. Soft Rain (bandpassed pink noise)
    const rainSrc = ctx.createBufferSource();
    rainSrc.buffer = noiseBuf;
    rainSrc.loop = true;
    const rainFilter = ctx.createBiquadFilter();
    rainFilter.type = 'lowpass';
    rainFilter.frequency.value = 1800;
    this.rainGain = ctx.createGain();
    this.rainGain.gain.value = 0;
    rainSrc.connect(rainFilter).connect(this.rainGain).connect(ctx.destination);
    rainSrc.start();

    // 2. Vinyl Warmth (crackle buffer)
    const crackleBuf = ctx.createBuffer(1, bufLen, ctx.sampleRate);
    const cOut = crackleBuf.getChannelData(0);
    for (let i = 0; i < bufLen; i++) {
      const hiss = (Math.random() * 2 - 1) * 0.025;
      const pop = Math.random() < 0.0005 ? (Math.random() * 2 - 1) * 0.85 : 0;
      cOut[i] = hiss + pop;
    }
    const vinylSrc = ctx.createBufferSource();
    vinylSrc.buffer = crackleBuf;
    vinylSrc.loop = true;
    const vinylFilter = ctx.createBiquadFilter();
    vinylFilter.type = 'highpass';
    vinylFilter.frequency.value = 900;
    this.vinylGain = ctx.createGain();
    this.vinylGain.gain.value = 0;
    vinylSrc.connect(vinylFilter).connect(this.vinylGain).connect(ctx.destination);
    vinylSrc.start();

    // 3. Cosmic Drone (A2 + E3 + B3 breathing pad)
    this.droneGain = ctx.createGain();
    this.droneGain.gain.value = 0;
    const droneLp = ctx.createBiquadFilter();
    droneLp.type = 'lowpass';
    droneLp.frequency.value = 520;
    [110, 164.81, 246.94].forEach((freq, i) => {
      const osc = ctx.createOscillator();
      osc.type = i === 0 ? 'sine' : 'triangle';
      osc.frequency.value = freq;
      const g = ctx.createGain();
      g.gain.value = i === 0 ? 0.22 : 0.09;
      osc.connect(g).connect(droneLp);
      osc.start();
    });
    const lfo = ctx.createOscillator();
    const lfoGain = ctx.createGain();
    lfo.frequency.value = 0.14;
    lfoGain.gain.value = 180;
    lfo.connect(lfoGain).connect(droneLp.frequency);
    lfo.start();
    droneLp.connect(this.droneGain).connect(ctx.destination);

    // 4. Night Breeze (slow modulated deep wind)
    const breezeSrc = ctx.createBufferSource();
    breezeSrc.buffer = noiseBuf;
    breezeSrc.loop = true;
    const breezeFilter = ctx.createBiquadFilter();
    breezeFilter.type = 'lowpass';
    breezeFilter.frequency.value = 420;
    const breezeLfo = ctx.createOscillator();
    const breezeLfoGain = ctx.createGain();
    breezeLfo.frequency.value = 0.09;
    breezeLfoGain.gain.value = 210;
    breezeLfo.connect(breezeLfoGain).connect(breezeFilter.frequency);
    breezeLfo.start();
    this.breezeGain = ctx.createGain();
    this.breezeGain.gain.value = 0;
    breezeSrc.connect(breezeFilter).connect(this.breezeGain).connect(ctx.destination);
    breezeSrc.start();
  }

  public updateSoundscape(state: SoundscapeState) {
    const anyActive = state.rain > 0.01 || state.vinyl > 0.01 || state.drone > 0.01 || state.breeze > 0.01;
    if (!anyActive && !this.soundscapesInitialized) return;
    const ctx = this.ensureContext();
    this.ensureSoundscapes();
    const now = ctx.currentTime;
    this.rainGain?.gain.setTargetAtTime(state.rain * 0.45, now, 0.08);
    this.vinylGain?.gain.setTargetAtTime(state.vinyl * 0.52, now, 0.08);
    this.droneGain?.gain.setTargetAtTime(state.drone * 0.28, now, 0.12);
    this.breezeGain?.gain.setTargetAtTime(state.breeze * 0.65, now, 0.12);
  }
}

export const audioEngine = new GravityWebAudioEngine();
