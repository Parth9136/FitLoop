import React, { useCallback, useEffect, useState } from 'react';
import { del, get, post } from '../api.js';

export default function AvatarStudio({ avatar, onClose, onAvatarChange, onAvatarDeleted }) {
  const [versions, setVersions] = useState([]);
  const [consents, setConsents] = useState([]);
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    try {
      const [versionData, consentData] = await Promise.all([
        get('/api/avatars/versions'),
        get('/api/avatars/consents')
      ]);
      setVersions(versionData);
      setConsents(consentData);
      setError('');
    } catch (err) {
      setError(err.message);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  async function activate(version) {
    setBusyId(version.id);
    try {
      const updated = await post(`/api/avatars/${version.id}/activate`, {});
      onAvatarChange(updated);
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function remove(version) {
    if (!window.confirm(`Delete avatar version ${version.version}? Its photo files will be removed.`)) return;
    setBusyId(version.id);
    try {
      await del(`/api/avatars/${version.id}`);
      if (avatar?.id === version.id) {
        onAvatarDeleted();
        return;
      }
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusyId(null);
    }
  }

  async function revoke(consent) {
    setBusyId(consent.id);
    try {
      await post(`/api/avatars/consents/${consent.id}/revoke`, {});
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal studio-modal" onClick={e => e.stopPropagation()}>
        <button className="modal-close" onClick={onClose} aria-label="Close">×</button>
        <div className="studio-modal-head">
          <span className="eyebrow">MY STUDIO</span>
          <h2>Avatar versions &amp; consent</h2>
          <p className="muted">Switch to an older photo or delete the data you no longer want stored.</p>
        </div>

        {error && <div className="error-banner">{error}</div>}

        <div className="studio-section">
          <h3>Your versions</h3>
          <div className="version-grid">
            {versions.map(version => (
              <article key={version.id} className={`version-card ${version.active ? 'active' : ''}`}>
                <div className="version-top">
                  <strong>Version {version.version}</strong>
                  {version.active && <span className="active-chip">Active</span>}
                </div>
                <p>{version.photos.length} photo{version.photos.length === 1 ? '' : 's'} · consent #{version.consentId}</p>
                <small>{version.createdAt ? new Date(version.createdAt).toLocaleString() : ''}</small>
                <div className="version-actions">
                  <button
                    className="btn outline small"
                    disabled={version.active || busyId === version.id}
                    onClick={() => activate(version)}
                  >Use this version</button>
                  <button
                    className="btn ghost small danger"
                    disabled={busyId === version.id}
                    onClick={() => remove(version)}
                  >Delete</button>
                </div>
              </article>
            ))}
            {versions.length === 0 && <p className="muted">No avatar versions yet.</p>}
          </div>
        </div>

        <div className="studio-section">
          <h3>Consent history</h3>
          <div className="consent-grid">
            {consents.map(consent => (
              <article key={consent.id} className={`consent-card ${consent.revokedAt ? 'revoked' : ''}`}>
                <div>
                  <strong>Consent #{consent.id}</strong>
                  <span>{consent.revokedAt ? 'Revoked' : 'Active'}</span>
                </div>
                <p>
                  Storage {consent.storageConsent ? '✓' : '×'} · Try-on {consent.tryOnConsent ? '✓' : '×'} · Sharing {consent.sharingConsent ? '✓' : '×'}
                </p>
                <small>{consent.createdAt ? new Date(consent.createdAt).toLocaleString() : ''}</small>
                {!consent.revokedAt && (
                  <button className="btn ghost small danger" disabled={busyId === consent.id} onClick={() => revoke(consent)}>
                    Revoke consent
                  </button>
                )}
              </article>
            ))}
            {consents.length === 0 && <p className="muted">No consent records yet.</p>}
          </div>
        </div>
      </div>
    </div>
  );
}
