import React, { useEffect, useState } from 'react';
import { get, post } from '../api.js';
import AvatarUpload from './AvatarUpload.jsx';
import PreviewCard from './PreviewCard.jsx';

export default function ProductModal({ product, avatar, photo, onAvatarReady, onTryOnComplete, onAddToCart, onClose }) {
  const [variant, setVariant] = useState(product.variants?.[0]);
  const [size, setSize] = useState(product.variants?.[0]?.size || 'M');
  const [recommendation, setRecommendation] = useState(null);
  const [job, setJob] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [heightCm, setHeightCm] = useState(() => {
    const saved = localStorage.getItem('fitloop.heightCm');
    return saved ? Number(saved) : (avatar?.heightCm || 170);
  });

  const fitTendency = variant?.sizeChart?.fitTendency || 'TRUE_TO_SIZE';

  useEffect(() => { if (heightCm) localStorage.setItem('fitloop.heightCm', String(heightCm)); }, [heightCm]);

  useEffect(() => {
    let cancelled = false;
    get(`/api/tryon/size-recommendation?size=${encodeURIComponent(size)}&fitTendency=${fitTendency}`)
      .then(data => { if (!cancelled) setRecommendation(data); })
      .catch(() => { if (!cancelled) setRecommendation(null); });
    return () => { cancelled = true; };
  }, [size, fitTendency]);

  function pickSize(nextSize) {
    setSize(nextSize);
    const next = (product.variants || []).find(v => v.size === nextSize);
    if (next) setVariant(next);
  }

  async function generate() {
    const avatarId = avatar?.id || avatar?.avatarId;
    if (!avatarId) {
      setError('Please save your avatar photo first (click "Save avatar & continue"), then generate the preview.');
      return;
    }
    if (!variant) { setError('Please select a size.'); return; }
    setBusy(true);
    setError('');
    try {
      const result = await post('/api/tryon/jobs', {
        avatarId,
        productVariantId: variant.id,
        size,
        sceneId: 'studio',
        colourHex: variant.colourHex,
        fitTendency,
        garmentImageUrl: product.imageUrl,
        productCategory: product.category,
        productName: product.name,
        userHeightCm: heightCm ? Number(heightCm) : null
      });
      setJob(result);
      onTryOnComplete?.(result);
    } catch (err) {
      setError(err.message || 'Try-on failed. Please try again.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={e => e.stopPropagation()}>
        <div className="modal-head">
          <div>
            <p className="eyebrow">Virtual try-on</p>
            <h2>{product.name}</h2>
          </div>
          <button className="btn ghost" onClick={onClose}>Close</button>
        </div>

        <div className="modal-grid">
          <div>
            <img
              className="modal-product"
              src={product.imageUrl}
              alt={product.name}
              onError={(e) => { e.currentTarget.src = '/garments/maroon-kurta.svg'; }}
            />
            <p className="muted">{product.description}</p>

            <div className="control">
              <label>Your height (cm) - used for fit/coverage estimate</label>
              <input
                type="number"
                min="120"
                max="220"
                value={heightCm}
                onChange={e => setHeightCm(e.target.value ? Number(e.target.value) : '')}
                placeholder="e.g. 170"
                style={{ width: '100%', padding: '10px', border: '1px solid #ddd', borderRadius: 10 }}
              />
            </div>

            <div className="control">
              <label>Size</label>
              <div className="size-row">
                {(product.variants || []).map(v => (
                  <button
                    key={v.id}
                    className={v.size === size ? 'size-pill active' : 'size-pill'}
                    onClick={() => pickSize(v.size)}
                  >
                    {v.size}
                  </button>
                ))}
              </div>
            </div>

            {recommendation && (
              <div className="recommendation">
                <strong>Pre-check (before AI): {recommendation.recommendedSize}</strong>
                <span>Size confidence {Math.round((recommendation.confidence || 0) * 100)}%</span>
                <ul>{(recommendation.reasons || []).map((r, i) => <li key={i}>{r}</li>)}</ul>
              </div>
            )}

            <button className="btn primary full" disabled={busy} onClick={generate}>
              {busy ? 'Generating preview...' : 'Generate try-on preview'}
            </button>

            <button
              className="btn outline full"
              style={{ marginTop: 10 }}
              disabled={!variant}
              onClick={() => onAddToCart?.({ ...variant, productName: product.name, imageUrl: product.imageUrl })}
            >
              Add selected size to cart
            </button>

            {error && <div className="error-banner" style={{ marginTop: 12 }}>{error}</div>}
            {job && (
              <p className="fine-print" style={{ marginTop: 10 }}>
                Result shown below. If the AI provider cannot generate a true garment try-on for this input, FitLoop
                shows a safe fallback instead of a fake overlay.
              </p>
            )}
          </div>

          <div>
            <AvatarUpload key={(avatar?.id || avatar?.avatarId) || 'no-avatar'} onReady={onAvatarReady} />
            {avatar && (
              <p className="fine-print" style={{ marginTop: 8 }}>
                Saved photo in use (avatar #{avatar?.id || avatar?.avatarId}). You will not need to recapture unless you
                replace it.
              </p>
            )}
            <PreviewCard
              job={job}
              photo={photo}
              colourHex={variant?.colourHex}
              product={product}
              selectedSize={size}
              heightCm={heightCm}
              recommendation={recommendation}
            />
          </div>
        </div>
      </div>
    </div>
  );
}
