import React from 'react';

function estimateCoverage(heightCm, category, size) {
  if (!heightCm) return null;
  const sizeAdj = { XS:-6, S:-4, M:0, L:4, XL:8, XXL:12 }[String(size||'M').toUpperCase()] ?? 0;
  const baseLen = 116 + sizeAdj;
  const hip = Math.round(heightCm * 0.45);
  const midThigh = Math.round(heightCm * 0.55);
  const knee = Math.round(heightCm * 0.62);
  const cat = (category||'').toLowerCase();
  let coverage = 'around hip';
  if (cat.includes('dress') || cat.includes('kurta') || cat.includes('saree')) {
    if (baseLen >= knee) coverage = 'near knee';
    else if (baseLen >= midThigh) coverage = 'around mid-thigh';
    else if (baseLen >= hip) coverage = 'below hip';
    else coverage = 'above hip';
  } else if (cat.includes('jacket') || cat.includes('shirt') || cat.includes('top')) {
    if (baseLen >= hip) coverage = 'below waist / around hip';
    else coverage = 'around waist';
  }
  return {
    baseLen,
    coverage,
    note: `Estimated garment length ~${baseLen} cm for size ${size}. For height ${heightCm} cm this usually falls ${coverage}. (Estimate based on size chart/height; actual fit varies by body proportions.)`
  };
}

export default function PreviewCard({ photo, job, product, colourHex, selectedSize, heightCm, recommendation }) {
  const garmentImg = product?.imageUrl;
  const resultUrl = job?.previewUrl;
  const isReal = resultUrl && !resultUrl.includes('/previews/') && !resultUrl.endsWith('.svg');
  const coverage = estimateCoverage(heightCm, product?.category, selectedSize || job?.size);
  const conf = job?.confidence ?? recommendation?.confidence ?? 0;

  return (
    <div className="preview-card">
      <div className="preview-stage real-preview">
        <div className="preview-panel">
          <span className="panel-label">Your photo</span>
          {photo ? <img className="preview-photo" src={photo} alt="Your photo" /> : <div className="preview-placeholder" />}
        </div>
        <div className="preview-panel">
          <span className="panel-label">Selected garment</span>
          {garmentImg ? <img className="preview-photo garment" src={garmentImg} alt={product?.name || 'Garment'} /> : <div className="preview-placeholder" />}
        </div>
      </div>

      {resultUrl && (
        <div className="ai-result">
          <span className="panel-label">
            {isReal ? 'AI try-on result (real)' : 'Illustrative preview (fallback, not real AI try-on)'}
          </span>
          <img className="ai-result-img" src={resultUrl} alt="Try-on result" />
          {!isReal && (
            <div className="coverage-box" style={{ margin: 12 }}>
              <strong>Real AI try-on was not generated</strong>
              <p style={{ marginTop: 8 }}>
                The provider could not create a true "worn on you" image for this request (quota/balance, provider
                outage, or garment image not suitable for VTON). This picture is a safe illustrative fallback, not a
                fake body fit.
              </p>
              {job?.errorMessage && <small className="muted" style={{ display: 'block', marginTop: 8 }}>{job.errorMessage}</small>}
              <p style={{ marginTop: 8 }}>
                Use the fit and coverage estimate below, which is based on your photo, the selected garment, your
                height and the size chart.
              </p>
            </div>
          )}
        </div>
      )}

      <div className="preview-info">
        <span className="eyebrow">{job ? 'RESULT: FIT & COVERAGE' : 'PRE-CHECK: FIT & COVERAGE'}</span>
        <h4>{product?.name || 'Select a product'}</h4>
        <p>
          Size {selectedSize || job?.size || '-'}{' '}
          {heightCm ? `- Height ${heightCm} cm` : '- Add height for coverage estimate'}
        </p>

        <div className="confidence-row">
          <div className="confidence-ring" style={{ '--pct': `${Math.round(conf * 100)}%` }}>
            <span>{Math.round(conf * 100)}%</span>
          </div>
          <div>
            <strong>Size confidence</strong>
            <small>Recommended: {job?.recommendation || recommendation?.recommendedSize || selectedSize || '-'}</small>
            <small style={{ display: 'block', color: '#7a6a67' }}>
              ({job ? 'from try-on result' : 'pre-check from size chart'})
            </small>
          </div>
        </div>

        {coverage && (
          <div className="coverage-box">
            <strong>Coverage estimate (how it may fit on your height)</strong>
            <p>{coverage.note}</p>
          </div>
        )}

        <ul className="reason-list">
          {(job?.reasons || recommendation?.reasons || []).map((reason, i) => <li key={i}>{reason}</li>)}
        </ul>
        {!job && (
          <p className="muted" style={{ marginTop: 8 }}>
            Pre-check uses size chart plus your height. Click "Generate try-on preview" to attempt the AI visual result.
          </p>
        )}
      </div>
    </div>
  );
}
