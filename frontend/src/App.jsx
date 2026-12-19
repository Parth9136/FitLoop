import React, { useEffect, useMemo, useState } from 'react';
import AuthPanel from './components/AuthPanel.jsx';
import Header from './components/Header.jsx';
import ProductCard from './components/ProductCard.jsx';
import ProductModal from './components/ProductModal.jsx';
import AvatarStudio from './components/AvatarStudio.jsx';
import { clearAuth, clearAvatar, get, readAuth, readAvatar, saveAvatar } from './api.js';

export default function App() {
  const [auth, setAuth] = useState(readAuth());
  const [avatarState, setAvatarState] = useState(readAvatar());
  const [products, setProducts] = useState([]);
  const [category, setCategory] = useState('All');
  const [selected, setSelected] = useState(null);
  const [lastJob, setLastJob] = useState(null);
  const [studioOpen, setStudioOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!auth) return;
    setLoading(true);
    get('/api/products')
      .then(setProducts)
      .catch(err => setError(err.message))
      .finally(() => setLoading(false));
  }, [auth]);

  const categories = useMemo(() => ['All', ...new Set(products.map(p => p.category))], [products]);
  const visible = category === 'All' ? products : products.filter(p => p.category === category);

  function logout() {
    clearAuth();
    clearAvatar();
    setAuth(null);
    setAvatarState(null);
    setSelected(null);
  }

  function handleAvatarReady(next) {
    const state = { avatar: next.avatar, photo: next.dataUrl };
    saveAvatar(state);
    setAvatarState(state);
  }

  function handleAvatarChange(nextAvatar) {
    const state = { ...avatarState, avatar: nextAvatar };
    saveAvatar(state);
    setAvatarState(state);
  }

  function handleAvatarDeleted() {
    clearAvatar();
    setAvatarState(null);
    setStudioOpen(false);
  }

  if (!auth) {
    return <AuthPanel onSuccess={setAuth} />;
  }

  return (
    <div className="app-shell">
      <Header auth={auth} avatarReady={Boolean(avatarState)} onLogout={logout} />

      <main>
        <section className="hero">
          <div className="hero-copy">
            <span className="eyebrow">YOUR FIT. YOUR PHOTO. YOUR DECISION.</span>
            <h1>Stop ordering<br /><em>five sizes</em> to keep one.</h1>
            <p>
              Preview festive kurtas and dresses on your own photo before checkout. Choose the size
              and occasion that actually feels like you.
            </p>
            <div className="hero-actions">
              <a className="btn primary" href="#collection">Explore the collection</a>
              <a className="btn ghost" href="#studio">Set up my avatar</a>
            </div>
          </div>
          <div className="hero-art">
            <div className="hero-card card-one">
              <span className="eyebrow">SIZE CONFIDENCE</span>
              <strong>M · 88%</strong>
              <small>True to size for this SKU</small>
            </div>
            <div className="hero-card card-two">
              <span className="eyebrow">OCCASION</span>
              <strong>Festive edit</strong>
              <small>See it in the moment</small>
            </div>
            <img src="/garments/hero-kurta.svg" alt="Featured kurta" />
          </div>
        </section>

        <section id="studio" className="studio-strip">
          <div>
            <span className="eyebrow">MY STUDIO</span>
            <h2>{avatarState ? 'Your avatar is ready.' : 'One photo. Every outfit.'}</h2>
            <p>
              {avatarState
                ? `Avatar version ${avatarState.avatar.version} is active. Open any product to try it on.`
                : 'Open a product and upload a full-body front photo to start.'}
            </p>
          </div>
          <div className="studio-status">
            <div className={`status-orb ${avatarState ? 'on' : ''}`}>{avatarState ? '✓' : '○'}</div>
            <div>
              <strong>{avatarState ? 'Try-on enabled' : 'Try-on not enabled'}</strong>
              <small>{lastJob ? `Last preview: ${lastJob.size} · ${Math.round(lastJob.confidence * 100)}% confidence` : 'No preview generated yet'}</small>
            </div>
            {avatarState && (
              <button className="btn outline small" onClick={() => setStudioOpen(true)}>Manage studio</button>
            )}
          </div>
        </section>

        <section id="collection" className="collection">
          <div className="section-head">
            <div>
              <span className="eyebrow">THE COLLECTION</span>
              <h2>Made for the moments that matter</h2>
            </div>
            <div className="filter-row">
              {categories.map(c => (
                <button key={c} className={category === c ? 'active' : ''} onClick={() => setCategory(c)}>{c}</button>
              ))}
            </div>
          </div>

          {error && <div className="error-banner">{error}</div>}
          {loading && <div className="loading">Loading the collection…</div>}

          <div className="product-grid">
            {visible.map(product => (
              <ProductCard key={product.id} product={product} onOpen={setSelected} />
            ))}
          </div>
        </section>
      </main>

      <footer>
        <span>FitLoop · Phase 1</span>
        <span>Phase 4 analytics intentionally pending</span>
      </footer>

      {studioOpen && avatarState && (
        <AvatarStudio
          avatar={avatarState.avatar}
          onClose={() => setStudioOpen(false)}
          onAvatarChange={handleAvatarChange}
          onAvatarDeleted={handleAvatarDeleted}
        />
      )}

      {selected && (
        <ProductModal
          product={selected}
          avatar={avatarState?.avatar}
          photo={avatarState?.photo}
          onAvatarReady={handleAvatarReady}
          onTryOnComplete={setLastJob}
          onClose={() => setSelected(null)}
        />
      )}
    </div>
  );
}
