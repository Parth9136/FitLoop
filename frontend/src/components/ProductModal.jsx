import React, { useEffect, useMemo, useState } from 'react';
import { get, post } from '../api.js';
import AvatarUpload from './AvatarUpload.jsx';
import PreviewCard from './PreviewCard.jsx';

const SCENES = [
  { id: 'festival', label: 'Festival' },
  { id: 'wedding', label: 'Wedding' },
  { id: 'office', label: 'Office' },
  { id: 'casual', label: 'Casual' }
];

export default function ProductModal({ product, avatar, photo, onAvatarReady, onTryOnComplete, onAddToCart, onClose }) {
  const [variant, setVariant] = useState(product.variants[0]);
  const [size, setSize] = useState(product.variants[0]?.size || 'M');
  const [scene, setScene] = useState('festival');
  const [recommendation, setRecommendation] = useState(null);
  const [job, setJob] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const fitTendency = variant?.sizeChart?.fitTendency || 'TRUE_TO_SIZE';

  useEffect(() => {
    let cancelled = false;
    get(`/api/tryon/size-recommendation?size=${encodeURIComponent(size)}&fitTendency=${fitTendency}`)
      .then(data => { if (!cancelled) setRecommendation(data); })
      .catch(() => { if (!cancelled) setRecommendation(null); });
    return () => { cancelled = true; };
  }, [size, fitTendency]);

  const sizeButtons = useMemo(() => {
    const order = ['XS', 'S', 'M', 'L', 'XL', 'XXL'];
    return product.variants.map(v => v.size).sort((a, b) => order.indexOf(a) - order.indexOf(b));
  }, [product]);

  async function tryOn() {
    if (!avatar) return;
    setBusy(true);
    setError('');
    setJob(null);
    try {
      const created = await post('/api/tryon/jobs', {
        avatarId: avatar.id,
        productVariantId: variant.id,
        size,
        sceneId: scene,
        colourHex: variant.colourHex,
        fitTendency
      });

      let current = created;
      for (let attempt = 0; attempt < 40 && current.status !== 'READY' && current.status !== 'FAILED'; attempt++) {
        await new Promise(resolve => setTimeout(resolve, 400));
        current = await get(`/api/tryon/jobs/${created.id}`);
      }
      if (current.status !== 'READY') {
        throw new Error(current.errorMessage || 'Preview generation did not finish');
      }
      setJob(current);
      onTryOnComplete(current);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={e => e.stopPropagation()}>
        <button className="modal-close" onClick={onClose} aria-label="Close">×</button>

        <div className="modal-grid">
          <div className="modal-garment">
            <img src={product.imageUrl} alt={product.name} />
            <div className="fit-note">
              <span className="eyebrow">FIT NOTE</span>
              <strong>{fitTendency.replaceAll('_', ' ')}</strong>
              <p>{variant?.sizeChart?.note}</p>
            </div>
          </div>

          <div className="modal-detail">
            <span className="eyebrow">{product.category}</span>
            <h2>{product.name}</h2>
            <p className="muted">{product.description}</p>
            <div className="price-line">₹{variant?.price?.toFixed(0)} <small>incl. taxes</small></div>

            <div className="option-block">
              <label>Size</label>
              <div className="size-row">
                {sizeButtons.map(s => (
                  <button key={s} className={`size-btn ${s === size ? 'active' : ''}`} onClick={() => setSize(s)}>{s}</button>
                ))}
              </div>
              {recommendation && recommendation.recommendedSize !== size && (
                <div className="recommend-hint">
                  We suggest <b>{recommendation.recommendedSize}</b> · {Math.round(recommendation.confidence * 100)}% confidence
                </div>
              )}
            </div>

            <div className="option-block">
              <label>Occasion</label>
              <div className="scene-row">
                {SCENES.map(s => (
                  <button key={s.id} className={`scene-btn ${scene === s.id ? 'active' : ''}`} onClick={() => setScene(s.id)}>{s.label}</button>
                ))}
              </div>
            </div>

            {!avatar ? (
              <AvatarUpload onReady={onAvatarReady} />
            ) : (
              <button className="btn primary full large" disabled={busy} onClick={tryOn}>
                {busy ? 'Generating your preview…' : `Try ${size} on my photo`}
              </button>
            )}

            {error && <div className="error-banner">{error}</div>}

            {job && (
              <>
                <PreviewCard photo={photo} job={job} product={product} />
                <button
                  className="btn primary full large cart-add"
                  onClick={() => onAddToCart({ variant, job })}
                >
                  Add size {job.size} to bag · ₹{variant?.price?.toFixed(0)}
                </button>
              </>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
