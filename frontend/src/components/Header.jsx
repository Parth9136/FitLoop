import React from 'react';

export default function Header({ auth, avatarReady, onLogout }) {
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
        <span className={`avatar-dot ${avatarReady ? 'ready' : ''}`}>
          {avatarReady ? 'Avatar ready' : 'No avatar yet'}
        </span>
      </nav>

      <div className="header-user">
        <span>{auth?.email}</span>
        <button className="btn ghost small" onClick={onLogout}>Sign out</button>
      </div>
    </header>
  );
}
