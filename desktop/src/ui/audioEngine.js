export const QUALITY_TIERS = [
  { id: 'ECO', label: 'Eco (50kbps Opus)', badge: 'OPUS 50k (Eco)' },
  { id: 'HIGH', label: 'High (128kbps AAC)', badge: 'AAC 128k' },
  { id: 'MASTER', label: 'Master (256kbps / 160k HQ)', badge: 'OPUS 160k HQ' },
];

export const EQ_BANDS = [
  { freq: 60, label: '60Hz' },
  { freq: 230, label: '230Hz' },
  { freq: 910, label: '910Hz' },
  { freq: 3600, label: '3.6kHz' },
  { freq: 14000, label: '14kHz' },
];

export const EQ_PRESETS = {
  Flat: [0, 0, 0, 0, 0],
  'Bass Boost': [7, 5, 1, 0, 1],
  Vocal: [-2, 0, 5, 4, 1],
  Electronic: [5, 3, -1, 3, 5],
  Rock: [4, 2, -1, 3, 4],
  Acoustic: [2, 1, 3, 2, 3],
};

export const SPEED_PRESETS = [0.5, 0.75, 0.9, 1.0, 1.1, 1.25, 1.5, 1.75, 2.0];

export function getBadgeForTier(tier) {
  return QUALITY_TIERS.find((t) => t.id === tier)?.badge || 'OPUS 160k HQ';
}

export function formatTime(seconds) {
  if (!Number.isFinite(seconds) || seconds < 0) return '0:00';
  const m = Math.floor(seconds / 60);
  const s = Math.floor(seconds % 60);
  return `${m}:${s < 10 ? '0' : ''}${s}`;
}

export function parseLrc(lrcText) {
  if (!lrcText) return [];
  const lines = lrcText.split('\n');
  const parsed = [];
  const timeRegex = /\[(\d{2}):(\d{2})\.(\d{2,3})\]/;
  for (const line of lines) {
    const match = timeRegex.exec(line);
    if (match) {
      const mins = parseInt(match[1], 10);
      const secs = parseInt(match[2], 10);
      const ms = parseInt(match[3].padEnd(3, '0'), 10);
      const timeSec = mins * 60 + secs + ms / 1000;
      const text = line.replace(timeRegex, '').trim();
      if (text) parsed.push({ time: timeSec, text });
    }
  }
  return parsed.sort((a, b) => a.time - b.time);
}

export class WebAudioProcessor {
  constructor(audioElement) {
    this.audio = audioElement;
    this.ctx = null;
    this.source = null;
    this.filters = [];
    this.compressor = null;
    this.gainNode = null;
    this.spatialOn = false;
    this.spatialWidth = 1.0;
    this.eqEnabled = true;
    this.eqGains = [0, 0, 0, 0, 0];
  }

  initIfNeeded() {
    if (this.ctx) {
      if (this.ctx.state === 'suspended') {
        this.ctx.resume().catch(() => {});
      }
      return;
    }
    try {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtx) return;
      this.ctx = new AudioCtx();
      this.source = this.ctx.createMediaElementSource(this.audio);

      let prevNode = this.source;
      this.filters = EQ_BANDS.map((band, index) => {
        const filter = this.ctx.createBiquadFilter();
        filter.type = index === 0 ? 'lowshelf' : index === EQ_BANDS.length - 1 ? 'highshelf' : 'peaking';
        filter.frequency.value = band.freq;
        filter.Q.value = 1.0;
        filter.gain.value = this.eqEnabled ? this.eqGains[index] : 0;
        prevNode.connect(filter);
        prevNode = filter;
        return filter;
      });

      this.compressor = this.ctx.createDynamicsCompressor();
      this.compressor.threshold.value = -18;
      this.compressor.knee.value = 24;
      this.compressor.ratio.value = 4;

      this.gainNode = this.ctx.createGain();
      this.gainNode.gain.value = 1.0;

      prevNode.connect(this.compressor);
      this.compressor.connect(this.gainNode);
      this.gainNode.connect(this.ctx.destination);
    } catch (_err) {
      // Fallback gracefully to direct HTML5 audio output if Web Audio fails
    }
  }

  applyEq(enabled, gains) {
    this.eqEnabled = enabled;
    this.eqGains = [...gains];
    if (!this.ctx || !this.filters.length) return;
    this.filters.forEach((filter, idx) => {
      filter.gain.setTargetAtTime(enabled ? gains[idx] || 0 : 0, this.ctx.currentTime, 0.02);
    });
  }

  applySpatial(enabled, width) {
    this.spatialOn = enabled;
    this.spatialWidth = width;
    if (!this.ctx || !this.compressor || !this.gainNode) return;
    const ratio = enabled ? 4 + width * 2 : 1;
    this.compressor.ratio.setTargetAtTime(ratio, this.ctx.currentTime, 0.05);
    this.gainNode.gain.setTargetAtTime(enabled ? 1.08 : 1.0, this.ctx.currentTime, 0.05);
  }
}
