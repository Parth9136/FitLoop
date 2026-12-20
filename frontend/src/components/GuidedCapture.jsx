import React, { useCallback, useEffect, useRef, useState } from 'react';

const VIEWS = [
  { id: 'FRONT', label: 'Front', hint: 'Stand straight, shoulders relaxed, arms slightly away from your body.' },
  { id: 'SIDE', label: 'Side', hint: 'Turn sideways. Keep your posture natural and show the full outfit length.' },
  { id: 'BACK', label: 'Back', hint: 'Turn away from the camera. Let the garment fall naturally.' }
];

function playShutter() {
  try {
    const Ctx = window.AudioContext || window.webkitAudioContext;
    if (!Ctx) return;
    const ctx = new Ctx();
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = 'square';
    osc.frequency.setValueAtTime(1200, ctx.currentTime);
    osc.frequency.exponentialRampToValueAtTime(180, ctx.currentTime + 0.08);
    gain.gain.setValueAtTime(0.0001, ctx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.25, ctx.currentTime + 0.01);
    gain.gain.exponentialRampToValueAtTime(0.0001, ctx.currentTime + 0.12);
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start();
    osc.stop(ctx.currentTime + 0.13);
    osc.onended = () => { ctx.close().catch(() => {}); };
  } catch {
    // no-op: sound is a hint only
  }
}

export default function GuidedCapture({ onCapture, onRemove, captured = {} }) {
  const videoRef = useRef(null);
  const streamRef = useRef(null);
  const analyzeRef = useRef(null);
  const lastCaptureRef = useRef(0);

  const [view, setView] = useState('FRONT');
  const [status, setStatus] = useState('idle');
  const [error, setError] = useState('');
  const [quality, setQuality] = useState(0);
  const [brightness, setBrightness] = useState(0);
  const [sharpness, setSharpness] = useState(0);
  const [autoMsg, setAutoMsg] = useState('');
  const [countdown, setCountdown] = useState(null); // null or 5..1

  const activeHint = VIEWS.find(v => v.id === view)?.hint || '';

  const analyzeFrame = useCallback(() => {
    const video = videoRef.current;
    if (!video || video.readyState < 2) return;
    const canvas = document.createElement('canvas');
    canvas.width = 80;
    canvas.height = 80;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    ctx.drawImage(video, 0, 0, 80, 80);
    const { data } = ctx.getImageData(0, 0, 80, 80);
    let total = 0;
    const luma = new Array(data.length / 4);
    for (let i = 0, p = 0; i < data.length; i += 4, p++) {
      const y = 0.299 * data[i] + 0.587 * data[i + 1] + 0.114 * data[i + 2];
      luma[p] = y;
      total += y;
    }
    const avg = total / luma.length;
    let edges = 0; let edgeCount = 0;
    for (let y = 1; y < 79; y++) {
      for (let x = 1; x < 79; x++) {
        const idx = y * 80 + x;
        edges += Math.abs(luma[idx] - luma[idx - 1]) + Math.abs(luma[idx] - luma[idx - 80]);
        edgeCount++;
      }
    }
    const sharp = edges / edgeCount;
    const lightScore = avg < 45 ? (avg / 45) * 60 : avg > 210 ? Math.max(0, 60 - (avg - 210) * 1.5) : 100;
    const sharpScore = Math.min(100, (sharp / 18) * 100);
    const overall = Math.max(0, Math.min(100, Math.round(lightScore * 0.45 + sharpScore * 0.55)));
    setBrightness(Math.round(avg));
    setSharpness(Math.round(sharp));
    setQuality(overall);
  }, []);

  useEffect(() => {
    let cancelled = false;
    async function startCamera() {
      setStatus('starting');
      setError('');
      try {
        const stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: 'user', width: { ideal: 1280 }, height: { ideal: 720 } },
          audio: false
        });
        if (cancelled) { stream.getTracks().forEach(t => t.stop()); return; }
        streamRef.current = stream;
        if (videoRef.current) {
          videoRef.current.srcObject = stream;
          await videoRef.current.play();
        }
        setStatus('live');
        analyzeRef.current = setInterval(analyzeFrame, 350);
      } catch (err) {
        setError(err.name === 'NotAllowedError'
          ? 'Camera permission was blocked. Allow camera access or use Upload photo.'
          : 'Camera is not available. Use Upload photo instead.');
        setStatus('error');
      }
    }
    startCamera();
    return () => {
      cancelled = true;
      if (analyzeRef.current) clearInterval(analyzeRef.current);
      if (streamRef.current) streamRef.current.getTracks().forEach(t => t.stop());
    };
  }, [analyzeFrame]);

  const capture = useCallback(async (auto = false) => {
    const video = videoRef.current;
    if (!video || video.readyState < 2) return;
    if (captured[view]) return;
    const canvas = document.createElement('canvas');
    canvas.width = 720;
    canvas.height = 960;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    const sourceW = video.videoWidth;
    const sourceH = video.videoHeight;
    const targetRatio = 3 / 4;
    let sx = 0; let sy = 0; let sw = sourceW; let sh = sourceH;
    if (sourceW / sourceH > targetRatio) {
      sw = Math.round(sourceH * targetRatio);
      sx = Math.round((sourceW - sw) / 2);
    } else {
      sh = Math.round(sourceW / targetRatio);
      sy = Math.round((sourceH - sh) / 2);
    }
    ctx.translate(canvas.width, 0);
    ctx.scale(-1, 1);
    ctx.drawImage(video, sx, sy, sw, sh, 0, 0, canvas.width, canvas.height);
    const dataUrl = canvas.toDataURL('image/jpeg', 0.84);
    const blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', 0.84));
    const file = new File([blob], `${view.toLowerCase()}.jpg`, { type: 'image/jpeg' });
    playShutter();
    onCapture({ view, dataUrl, file, qualityScore: quality });
    setAutoMsg(auto ? `${view} captured automatically.` : `${view} captured.`);
    setCountdown(null);
    const next = VIEWS[VIEWS.findIndex(v => v.id === view) + 1];
    if (next) {
      setTimeout(() => { setView(next.id); setAutoMsg(''); }, 900);
    }
  }, [captured, onCapture, quality, view]);

  // Countdown: when aligned (good quality) hold for 5 seconds, then auto-capture.
  useEffect(() => {
    if (status !== 'live' || captured[view]) { setCountdown(null); return; }
    const aligned = quality >= 72;
    if (!aligned) { setCountdown(null); return; }
    setCountdown(prev => (prev === null ? 5 : prev));
  }, [quality, status, view, captured]);

  useEffect(() => {
    if (countdown === null) return;
    if (captured[view]) { setCountdown(null); return; }
    if (quality < 72) { setCountdown(null); return; }
    if (countdown === 0) {
      const now = Date.now();
      if (now - lastCaptureRef.current > 1500) {
        lastCaptureRef.current = now;
        capture(true);
      }
      return;
    }
    const t = setTimeout(() => setCountdown(c => (c === null ? null : c - 1)), 1000);
    return () => clearTimeout(t);
  }, [countdown, quality, view, captured, capture]);

  function handleRetake() {
    onRemove?.(view);
    setCountdown(null);
    setAutoMsg('');
  }

  const isCaptured = !!captured[view];

  return (
    <div className="guided-capture">
      <div className="capture-tabs">
        {VIEWS.map(item => (
          <button
            key={item.id}
            type="button"
            className={view === item.id ? 'active' : ''}
            onClick={() => { setCountdown(null); setAutoMsg(''); setView(item.id); }}
          >
            {item.label}
            {captured[item.id] && <span className="tick">OK</span>}
          </button>
        ))}
      </div>

      <div className="camera-shell">
        <video ref={videoRef} playsInline muted className={status === 'live' ? 'live' : ''} />
        <div className="pose-overlay" aria-hidden="true">
          <svg viewBox="0 0 220 320">
            <rect className="pose-frame" x="18" y="10" width="184" height="300" rx="26" />
            <circle className="pose-joint" cx="110" cy="58" r="11" />
            <line className="pose-line" x1="110" y1="69" x2="110" y2="176" />
            <line className="pose-line" x1="72" y1="88" x2="110" y2="110" />
            <line className="pose-line" x1="148" y1="88" x2="110" y2="110" />
            <line className="pose-line" x1="110" y1="176" x2="82" y2="272" />
            <line className="pose-line" x1="110" y1="176" x2="138" y2="272" />
            <circle className="pose-joint" cx="72" cy="88" r="7" />
            <circle className="pose-joint" cx="148" cy="88" r="7" />
            <circle className="pose-joint" cx="82" cy="272" r="7" />
            <circle className="pose-joint" cx="138" cy="272" r="7" />
          </svg>
          <span className="pose-label">{view} pose guide</span>
        </div>

        {countdown !== null && !isCaptured && (
          <div className="countdown-overlay" aria-live="polite">
            <div className="countdown-bubble">
              <span className="countdown-num">{countdown}</span>
              <small>Hold still...</small>
            </div>
          </div>
        )}

        {isCaptured && (
          <div className="captured-overlay">
            <span>{view} captured</span>
          </div>
        )}

        {status !== 'live' && !error && <div className="camera-status">Starting camera...</div>}
      </div>

      <p className="capture-hint">{activeHint}</p>
      {autoMsg && <p className="auto-msg">{autoMsg}</p>}
      {!isCaptured && status === 'live' && (
        <p className="auto-msg" style={{ color: countdown !== null ? '#1a7a3a' : '#6b5a57' }}>
          {countdown !== null
            ? `Aligned - capturing in ${countdown}s...`
            : 'Align with the guide. Auto-capture starts when you are steady.'}
        </p>
      )}

      <div className="quality-panel">
        <div className="quality-head">
          <span>Live quality check</span>
          <strong className={quality >= 72 ? 'good' : quality >= 45 ? 'ok' : ''}>{quality || '--'}</strong>
        </div>
        <div className="quality-bar"><span style={{ width: `${quality}%` }} /></div>
        <div className="quality-meta">
          <span>Light {brightness || '--'}</span>
          <span>Sharpness {sharpness || '--'}</span>
          <small>Auto-captures after 5s when aligned. No video is uploaded.</small>
        </div>
      </div>

      {error && <div className="error-banner">{error}</div>}

      <div style={{ display: 'flex', gap: 10 }}>
        <button
          type="button"
          className="btn primary full"
          disabled={status !== 'live' || quality < 45 || isCaptured}
          onClick={() => capture(false)}
        >
          {isCaptured ? `${view} captured` : `Capture ${view.toLowerCase()} now`}
        </button>
        {isCaptured && (
          <button type="button" className="btn outline" style={{ whiteSpace: 'nowrap' }} onClick={handleRetake}>Retake</button>
        )}
      </div>
      <small className="fine-print">Front photo is required. Side and back improve fit confidence. Your photo is saved for next time.</small>
    </div>
  );
}
