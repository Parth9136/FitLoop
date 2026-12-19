import React from 'react';

export default function PreviewCard({ photo, job, product }) {
  const colour = job?.colourHex || product?.variants?.[0]?.colourHex || '#7B2338';

  return (
    <div className="preview-card">
      <div className="preview-stage" style={{ '--garment': colour }}>
        {photo ? <img className="preview-person" src={photo} alt="Your photo" /> : <div className="preview-placeholder" />}
        <svg className="preview-garment" viewBox="0 0 200 260" aria-hidden="true">
          <path d="M70 28 L100 44 L130 28 L166 58 L146 92 L132 80 L138 238 L62 238 L68 80 L54 92 L34 58 Z" fill="var(--garment)" />
          <path d="M100 44 L100 238" stroke="rgba(255,255,255,.28)" strokeWidth="2" />
          <path d="M70 28 Q100 64 130 28" fill="none" stroke="rgba(255,255,255,.45)" strokeWidth="3" />
        </svg>
        <span className="preview-watermark">AI preview · for reference only</span>
      </div>

      <div className="preview-info">
        <span className="eyebrow">YOUR PREVIEW</span>
        <h4>{product.name}</h4>
        <p>Size {job?.size} · {job?.sceneId || 'Festival'}</p>
        <div className="confidence-row">
          <div className="confidence-ring" style={{ '--pct': `${Math.round((job?.confidence || 0) * 100)}%` }}>
            <span>{Math.round((job?.confidence || 0) * 100)}%</span>
          </div>
          <div>
            <strong>Size confidence</strong>
            <small>Recommended: {job?.recommendation || job?.size}</small>
          </div>
        </div>
        <ul className="reason-list">
          {(job?.reasons || []).map(reason => <li key={reason}>{reason}</li>)}
        </ul>
      </div>
    </div>
  );
}
