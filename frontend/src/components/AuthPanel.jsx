import React, { useState } from 'react';
import { post, saveAuth } from '../api.js';

export default function AuthPanel({ onSuccess }) {
  const [mode, setMode] = useState('login');
  const [email, setEmail] = useState('parth@example.com');
  const [password, setPassword] = useState('password123');
  const [fullName, setFullName] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError('');
    try {
      const payload = mode === 'login'
        ? { email, password }
        : { email, password, fullName: fullName || null };
      const response = await post(`/api/auth/${mode}`, payload);
      saveAuth(response);
      onSuccess(response);
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-shell">
      <section className="auth-copy">
        <span className="eyebrow">FITLOOP · PHASE 1</span>
        <h1>See the outfit on <em>you</em>, not on a model.</h1>
        <p>
          Upload one photo, preview the kurta or dress in your size, and check the occasion look
          before you order. Fewer guesses. Fewer returns.
        </p>
        <div className="auth-points">
          <div><b>01</b><span>Personal try-on preview</span></div>
          <div><b>02</b><span>Explainable size confidence</span></div>
          <div><b>03</b><span>Festival &amp; occasion scenes</span></div>
        </div>
      </section>

      <form className="auth-card" onSubmit={submit}>
        <div className="segmented">
          <button type="button" className={mode === 'login' ? 'active' : ''} onClick={() => setMode('login')}>Sign in</button>
          <button type="button" className={mode === 'register' ? 'active' : ''} onClick={() => setMode('register')}>Create account</button>
        </div>

        <h2>{mode === 'login' ? 'Welcome back' : 'Join FitLoop'}</h2>
        <p className="muted">Demo credentials are pre-filled for sign in.</p>

        {mode === 'register' && (
          <label>
            Full name
            <input value={fullName} onChange={e => setFullName(e.target.value)} placeholder="Your name" />
          </label>
        )}
        <label>
          Email
          <input type="email" value={email} onChange={e => setEmail(e.target.value)} required />
        </label>
        <label>
          Password
          <input type="password" value={password} onChange={e => setPassword(e.target.value)} required minLength="8" />
        </label>

        {error && <div className="error-banner">{error}</div>}
        <button className="btn primary full" disabled={busy}>
          {busy ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'}
        </button>
      </form>
    </main>
  );
}
