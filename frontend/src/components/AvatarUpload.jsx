import React, { useState } from 'react';
import { post, postMultipart } from '../api.js';
import { compressImage } from '../image.js';

export default function AvatarUpload({ onReady }) {
  const [file, setFile] = useState(null);
  const [preview, setPreview] = useState(null);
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
    } catch (err) {
      setError(err.message);
    }
  }

  async function upload() {
    if (!file) return;
    setBusy(true);
    setError('');
    try {
      const savedConsent = await post('/api/avatars/consents', consent);
      const form = new FormData();
      form.append('consentId', savedConsent.id);
      form.append('front', file);
      const avatar = await postMultipart('/api/avatars', form, { 'X-Pose-Quality': '88' });
      onReady({ avatar, dataUrl: preview });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="avatar-upload">
      <h4>Create your try-on avatar</h4>
      <p className="muted">One full-body front photo is enough for Phase 1.</p>

      <label className="photo-drop">
        {preview ? <img src={preview} alt="Your preview" /> : <span>Choose a full-body photo</span>}
        <input type="file" accept="image/*" onChange={pick} />
      </label>

      <div className="consent-list">
        <label><input type="checkbox" checked={consent.storageConsent} onChange={e => setConsent(c => ({ ...c, storageConsent: e.target.checked }))} /> Store my photo securely</label>
        <label><input type="checkbox" checked={consent.tryOnConsent} onChange={e => setConsent(c => ({ ...c, tryOnConsent: e.target.checked }))} /> Use it to generate previews</label>
        <label><input type="checkbox" checked={consent.sharingConsent} onChange={e => setConsent(c => ({ ...c, sharingConsent: e.target.checked }))} /> Allow sharing previews with friends</label>
      </div>

      {error && <div className="error-banner">{error}</div>}
      <button className="btn primary full" disabled={!file || busy || !consent.storageConsent || !consent.tryOnConsent} onClick={upload}>
        {busy ? 'Uploading…' : 'Save avatar & continue'}
      </button>
      <small className="fine-print">Photos are compressed in your browser and stored locally for this demo. No continuous video is recorded.</small>
    </div>
  );
}
