import React from 'react';

export default function Header({ auth, avatarReady, cartCount = 0, onOrders, onCart, onLogout }) {
  return (
    <header className="site-header">
      <div className="brand">
        <span className="brand-mark">FL</span>
        <div>
          <strong>FitLoop</strong>
          <small>try it on, then decide</small>
        </div>
      </div>

      <nav className="site-nav">
        <a href="#collection">Collection</a>
        <a href="#studio">My studio</a>
        <button className="nav-link" onClick={onOrders}>Orders</button>
        <span className={`avatar-dot ${avatarReady ? 'ready' : ''}`}>
          {avatarReady ? 'Avatar ready' : 'No avatar yet'}
        </span>
      </nav>

      <div className="header-user">
        <button className="cart-button" onClick={onCart} aria-label="Open cart">
          Cart <span>{cartCount}</span>
        </button>
        <span>{auth?.email}</span>
        <button className="btn ghost small" onClick={onLogout}>Sign out</button>
      </div>
    </header>
  );
}
