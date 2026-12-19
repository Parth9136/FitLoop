import React, { useCallback, useEffect, useRef, useState } from 'react';

const VIEWS = [
  { id: 'FRONT', label: 'Front', hint: 'Stand straight, shoulders relaxed, arms slightly away from your body.' },
  { id: 'SIDE', label: 'Side', hint: 'Turn sideways. Keep your posture natural and show the full outfit length.' },
  { id: 'BACK', label: 'Back', hint: 'Turn away from the camera. Let the garment fall naturally.' }
];

export default function GuidedCapture({ onCapture, captured = {} }) {
  const videoRef = useRef(null);
  const streamRef = useRef(null);
  const frameRef = useRef(null);
  const analyzeRef = useRef(null);

  const [view, setView] = useState('FRONT');
  const [status, setStatus] = useState('idle');
  const [error, setError] = useState('');
  const [quality, setQuality] = useState(0);
  const [brightness, setBrightness] = useState(0);
  const [sharpness, setSharpness] = useState(0);

  const activeHint = VIEWS.find(v => v.id === view)?.hint || '';

  const analyzeFrame = useCallback(() => {
    const video = videoRef.current;
    if (!video || video.readyState < 2) return;

    const canvas = document.createElement('canvas');
    canvas.width = 80;
    canvas.height = 80;
    const ctx = canvas.getContext('2d', { willReadFrequently: true });
    ctx.drawImage(video, 0, 0, 80, 80);
    const pixels = ctx.getImageData(0, 0, 80, 80).data;

    let sum = 0;
    let diff = 0;
    let count = 0;
    for (let y = 1; y < 79; y += 2) {
      for (let x = 1; x < 79; x += 2) {
        const i = (y * 80 + x) * 4;
        const l = 0.299 * pixels[i] + 0.587 * pixels[i + 1] + 0.114 * pixels[i + 2];
        const right = 0.299 * pixels[i + 4] + 0.587 * pixels[i + 5] + 0.114 * pixels[i + 6];
        sum += l;
        diff += Math.abs(l - right);
        count++;
      }
    }

    const avg = sum / Math.max(1, count);
    const avgDiff = diff / Math.max(1, count);
    const lightScore = Math.max(0, 100 - Math.abs(avg - 145) * 1.5);
    const sharpScore = Math.min(100, avgDiff * 9);
    const total = Math.round(lightScore * 0.45 + sharpScore * 0.55);

    setBrightness(Math.round(lightScore));
    setSharpness(Math.round(sharpScore));
    setQuality(total);
  }, []);

  useEffect(() => {
    let cancelled = false;

    async function start() {
      if (!navigator.mediaDevices?.getUserMedia) {
        setError('Camera is not available in this browser. Use the upload option instead.');
        return;
      }
      try {
        const stream = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: 'user', width: { ideal: 1280 }, height: { ideal: 960 } },
          audio: false
        });
        if (cancelled) {
          stream.getTracks().forEach(track => track.stop());
          return;
        }
        streamRef.current = stream;
        if (videoRef.current) {
          videoRef.current.srcObject = stream;
          await videoRef.current.play();
        }
        setStatus('live');
        setError('');
      } catch (err) {
        setError(err.name === 'NotAllowedError'
          ? 'Camera permission was denied. Use the upload option instead.'
          : 'Could not start the camera. Use the upload option instead.');
      }
    }

    start();
    return () => {
      cancelled = true;
      streamRef.current?.getTracks().forEach(track => track.stop());
      streamRef.current = null;
      if (frameRef.current) cancelAnimationFrame(frameRef.current);
      if (analyzeRef.current) clearInterval(analyzeRef.current);
    };
  }, []);

  useEffect(() => {
    if (status !== 'live') return undefined;
    analyzeRef.current = setInterval(analyzeFrame, 350);
    return () => clearInterval(analyzeRef.current);
  }, [status, analyzeFrame]);

  async function capture() {
    const video = videoRef.current;
    if (!video || video.readyState < 2) return;

    const canvas = document.createElement('canvas');
    const maxWidth = 900;
    const scale = Math.min(1, maxWidth / video.videoWidth);
    canvas.width = Math.round(video.videoWidth * scale);
    canvas.height = Math.round(video.videoHeight * scale);

    const ctx = canvas.getContext('2d');
    ctx.translate(canvas.width, 0);
    ctx.scale(-1, 1);
    ctx.drawImage(video, 0, 0, canvas.width, canvas.height);

    const dataUrl = canvas.toDataURL('image/jpeg', 0.82);
    const blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', 0.82));
    const file = new File([blob], `${view.toLowerCase()}.jpg`, { type: 'image/jpeg' });
    onCapture({ view, dataUrl, file, qualityScore: quality });

    const next = VIEWS[VIEWS.findIndex(v => v.id === view) + 1];
    setView(next?.id || 'FRONT');
  }

  return (
    <div className="guided-capture">
      <div className="capture-tabs">
        {VIEWS.map(item => (
          <button
            key={item.id}
            type="button"
            className={view === item.id ? 'active' : ''}
            onClick={() => setView(item.id)}
          >
            {item.label}
            {captured[item.id] && <span className="tick">✓</span>}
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

        {status !== 'live' && !error && <div className="camera-status">Starting camera…</div>}
      </div>

      <p className="capture-hint">{activeHint}</p>

      <div className="quality-panel">
        <div className="quality-head">
          <span>Live quality check</span>
          <strong className={quality >= 70 ? 'good' : quality >= 45 ? 'ok' : ''}>{quality || '--'}</strong>
        </div>
        <div className="quality-bar"><span style={{ width: `${quality}%` }} /></div>
        <div className="quality-meta">
          <span>Light {brightness || '--'}</span>
          <span>Sharpness {sharpness || '--'}</span>
          <small>No video is uploaded. Only the still frame you capture is saved.</small>
        </div>
      </div>

      {error && <div className="error-banner">{error}</div>}

      <button
        type="button"
        className="btn primary full"
        disabled={status !== 'live' || quality < 45}
        onClick={capture}
      >
        Capture {view.toLowerCase()} still
      </button>
      <small className="fine-print">Mirrored preview · front photo required, side and back improve fit confidence.</small>
    </div>
  );
}
