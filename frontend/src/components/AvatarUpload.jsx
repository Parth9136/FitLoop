import React, { useState } from 'react';
import { post, postMultipart } from '../api.js';
import { compressImage } from '../image.js';
import GuidedCapture from './GuidedCapture.jsx';

export default function AvatarUpload({ onReady }) {
  const [mode, setMode] = useState('upload');
  const [file, setFile] = useState(null);
  const [preview, setPreview] = useState(null);
  const [captured, setCaptured] = useState({});
  const [consent, setConsent] = useState({ storageConsent: true, tryOnConsent: true, sharingConsent: false });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function pick(event) {
    const chosen = event.target.files?.[0];
    if (!chosen) return;
    try {
      const compressed = await compressImage(chosen);
      setFile(compressed.file);
      setPreview(compressed.dataUrl);
      setError('');
    } catch (err) {
      setError(err.message);
    }
  }

  function handleCapture(shot) {
    setCaptured(current => {
      const next = { ...current, [shot.view]: shot };
      if (next.FRONT) { setPreview(next.FRONT.dataUrl); setFile(next.FRONT.file); }
      return next;
    });
    setError('');
  }

  function handleRemove(view) {
    setCaptured(current => {
      const next = { ...current };
      delete next[view];
      if (view === 'FRONT') {
        const f = next.FRONT || null;
        setPreview(f?.dataUrl || null);
        setFile(f?.file || null);
      }
      return next;
    });
  }

  async function upload() {
    if (!file) return;
    setBusy(true);
    setError('');
    try {
      const savedConsent = await post('/api/avatars/consents', consent);
      const form = new FormData();
      form.append('consentId', savedConsent.id);
      form.append('front', captured.FRONT?.file || file);
      if (captured.SIDE) form.append('side', captured.SIDE.file);
      if (captured.BACK) form.append('back', captured.BACK.file);
      const h = localStorage.getItem('fitloop.heightCm');
      if (h) form.append('heightCm', h);
      form.append('fitPreference', localStorage.getItem('fitloop.fitPreference') || 'REGULAR');
      const poseQuality = captured.FRONT?.qualityScore || 88;
      const avatar = await postMultipart('/api/avatars', form, { 'X-Pose-Quality': String(poseQuality) });
      onReady({ avatar, dataUrl: preview });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  const hasFront = Boolean(captured.FRONT?.file || file);
  const capturedCount = Object.keys(captured).length;

  return (
    <div className="avatar-upload">
      <div className="capture-mode-row">
        <h4>Create your try-on avatar</h4>
        <div className="capture-tabs compact">
          <button type="button" className={mode === 'upload' ? 'active' : ''} onClick={() => setMode('upload')}>Upload</button>
          <button type="button" className={mode === 'camera' ? 'active' : ''} onClick={() => setMode('camera')}>Guided camera</button>
        </div>
      </div>
      <p className="muted">
        {mode === 'upload'
          ? 'One full-body front photo is enough. We compress it in your browser before upload.'
          : 'Align with the pose guide. Hold steady for a 5-second countdown and the photo will be captured automatically (with a click sound). You can retake any shot.'}
      </p>

      {mode === 'upload' ? (
        <label className="photo-drop">
          {preview ? <img src={preview} alt="Your preview" /> : <span>Choose a full-body photo</span>}
          <input type="file" accept="image/*" onChange={pick} />
        </label>
      ) : (
        <GuidedCapture onCapture={handleCapture} onRemove={handleRemove} captured={captured} />
      )}

      {mode === 'camera' && capturedCount > 0 && (
        <div className="captured-strip">
          {['FRONT', 'SIDE', 'BACK'].filter(v => captured[v]).map(view => (
            <div key={view} className="captured-thumb">
              <img src={captured[view].dataUrl} alt={`${view} capture`} />
              <span>{view} - {captured[view].qualityScore}</span>
              <button type="button" className="thumb-remove" onClick={() => handleRemove(view)}>Retake</button>
            </div>
          ))}
        </div>
      )}

      <div className="consent-list">
        <label><input type="checkbox" checked={consent.storageConsent} onChange={e => setConsent(c => ({ ...c, storageConsent: e.target.checked }))} /> Store my photo securely</label>
        <label><input type="checkbox" checked={consent.tryOnConsent} onChange={e => setConsent(c => ({ ...c, tryOnConsent: e.target.checked }))} /> Use it to generate previews</label>
        <label><input type="checkbox" checked={consent.sharingConsent} onChange={e => setConsent(c => ({ ...c, sharingConsent: e.target.checked }))} /> Allow sharing previews with friends</label>
      </div>

      {error && <div className="error-banner">{error}</div>}
      <button
        className="btn primary full"
        disabled={!hasFront || busy || !consent.storageConsent || !consent.tryOnConsent}
        onClick={upload}
      >
        {busy ? 'Uploading...' : 'Save avatar & continue'}
      </button>
      <small className="fine-print">No continuous recording. You can delete your avatar and previews from My Studio.</small>
    </div>
  );
}
