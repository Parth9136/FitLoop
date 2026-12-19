import React, { useCallback, useEffect, useMemo, useState } from 'react';
import AuthPanel from './components/AuthPanel.jsx';
import Header from './components/Header.jsx';
import ProductCard from './components/ProductCard.jsx';
import ProductModal from './components/ProductModal.jsx';
import AvatarStudio from './components/AvatarStudio.jsx';
import CartDrawer from './components/CartDrawer.jsx';
import OrdersPanel from './components/OrdersPanel.jsx';
import ReturnModal from './components/ReturnModal.jsx';
import { clearAuth, clearAvatar, del, get, post, readAuth, readAvatar, saveAvatar } from './api.js';

export default function App() {
  const [auth, setAuth] = useState(readAuth());
  const [avatarState, setAvatarState] = useState(readAvatar());
  const [products, setProducts] = useState([]);
  const [cart, setCart] = useState({ items: [], total: 0 });
  const [orders, setOrders] = useState([]);
  const [returns, setReturns] = useState([]);
  const [category, setCategory] = useState('All');
  const [selected, setSelected] = useState(null);
  const [lastJob, setLastJob] = useState(null);
  const [studioOpen, setStudioOpen] = useState(false);
  const [cartOpen, setCartOpen] = useState(false);
  const [ordersOpen, setOrdersOpen] = useState(false);
  const [returnOrder, setReturnOrder] = useState(null);
  const [busyId, setBusyId] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const loadCommerce = useCallback(async () => {
    const [cartData, orderData, returnData] = await Promise.all([
      get('/api/cart'),
      get('/api/orders'),
      get('/api/returns/mine')
    ]);
    setCart(cartData);
    setOrders(orderData);
    setReturns(returnData);
  }, []);

  useEffect(() => {
    if (!auth) return;
    setLoading(true);
    Promise.all([get('/api/products'), loadCommerce()])
      .then(([productData]) => {
        setProducts(productData);
        setError('');
      })
      .catch(err => setError(err.message))
      .finally(() => setLoading(false));
  }, [auth, loadCommerce]);

  const categories = useMemo(() => ['All', ...new Set(products.map(p => p.category))], [products]);
  const visible = category === 'All' ? products : products.filter(p => p.category === category);
  const cartCount = (cart?.items || []).reduce((sum, item) => sum + item.quantity, 0);

  function logout() {
    clearAuth();
    clearAvatar();
    setAuth(null);
    setAvatarState(null);
    setSelected(null);
    setCart({ items: [], total: 0 });
    setOrders([]);
    setReturns([]);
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

  async function runAction(id, action) {
    setBusyId(id);
    setError('');
    try {
      await action();
      await loadCommerce();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusyId(null);
    }
  }

  function addToCart({ variant, job }) {
    return runAction(`cart-${variant.id}`, async () => {
      await post('/api/cart/items', { variantId: variant.id, quantity: 1 });
      setSelected(null);
      setCartOpen(true);
    });
  }

  function checkout() {
    const idempotencyKey = globalThis.crypto?.randomUUID?.()
      || `fl-${Date.now()}-${Math.random().toString(16).slice(2)}`;
    return runAction('checkout', async () => {
      await post('/api/orders/checkout', {
        idempotencyKey,
        tryOnSessionId: lastJob?.id ?? null,
        recommendedSize: lastJob?.recommendation ?? null
      });
      setCartOpen(false);
      setOrdersOpen(true);
    });
  }

  if (!auth) {
    return <AuthPanel onSuccess={setAuth} />;
  }

  return (
    <div className="app-shell">
      <Header
        auth={auth}
        avatarReady={Boolean(avatarState)}
        cartCount={cartCount}
        onOrders={() => setOrdersOpen(true)}
        onCart={() => setCartOpen(true)}
        onLogout={logout}
      />

      <main>
        <section className="hero">
          <div className="hero-copy">
            <span className="eyebrow">YOUR FIT. YOUR PHOTO. YOUR DECISION.</span>
            <h1>Stop ordering<br /><em>five sizes</em> to keep one.</h1>
            <p>
              Preview festive kurtas and dresses on your own photo before checkout. Choose the size
              and occasion that actually feels like you — and if it still does not work, return fairly.
            </p>
            <div className="hero-actions">
              <a className="btn primary" href="#collection">Explore the collection</a>
              <button className="btn ghost" onClick={() => setOrdersOpen(true)}>Track orders &amp; returns</button>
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
        <span>FitLoop · Phases 1–3</span>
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

      {cartOpen && (
        <CartDrawer
          cart={cart}
          busy={busyId === 'checkout'}
          onClose={() => setCartOpen(false)}
          onRemove={id => runAction(`remove-${id}`, () => del(`/api/cart/items/${id}`))}
          onCheckout={checkout}
        />
      )}

      {ordersOpen && (
        <OrdersPanel
          orders={orders}
          returns={returns}
          busyId={busyId}
          onClose={() => setOrdersOpen(false)}
          onAdvance={(id, status) => runAction(`order-${id}`, () => post(`/api/orders/${id}/status`, { status }))}
          onReturn={setReturnOrder}
          onExchange={id => runAction(`return-${id}`, () => post(`/api/returns/${id}/exchange`, {}))}
          onInspect={(id, pass) => runAction(`return-${id}`, () => post(`/api/returns/${id}/inspect`, {
            tagsStatus: pass ? 'TAGS_ATTACHED' : 'TAGS_REMOVED',
            condition: pass ? 'NEW' : 'WORN',
            skuMatch: true,
            evidenceUrls: [pass ? 'warehouse/front.jpg' : 'warehouse/worn.jpg']
          }))}
          onRefund={id => runAction(`refund-${id}`, () => post(`/api/returns/${id}/refund`, {}))}
        />
      )}

      {returnOrder && (
        <ReturnModal
          order={returnOrder}
          busy={busyId === 'return-create'}
          onClose={() => setReturnOrder(null)}
          onSubmit={payload => runAction('return-create', async () => {
            await post('/api/returns', payload);
            setReturnOrder(null);
            setOrdersOpen(true);
          })}
        />
      )}

      {selected && (
        <ProductModal
          product={selected}
          avatar={avatarState?.avatar}
          photo={avatarState?.photo}
          onAvatarReady={handleAvatarReady}
          onTryOnComplete={setLastJob}
          onAddToCart={addToCart}
          onClose={() => setSelected(null)}
        />
      )}
    </div>
  );
}
