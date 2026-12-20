const AUTH_KEY = 'fitloop.auth';
const AVATAR_KEY = 'fitloop.avatar';

export function readAuth() {
  try { return JSON.parse(localStorage.getItem(AUTH_KEY) || 'null'); } catch { return null; }
}
export function saveAuth(auth) { localStorage.setItem(AUTH_KEY, JSON.stringify(auth)); }
export function clearAuth() { localStorage.removeItem(AUTH_KEY); }

export function readAvatar() {
  try { return JSON.parse(localStorage.getItem(AVATAR_KEY) || 'null'); } catch { return null; }
}
export function saveAvatar(avatar) { localStorage.setItem(AVATAR_KEY, JSON.stringify(avatar)); }
export function clearAvatar() { localStorage.removeItem(AVATAR_KEY); }

function headers(extra = {}) {
  const auth = readAuth();
  return {
    'Content-Type': 'application/json',
    ...(auth?.accessToken ? { Authorization: `Bearer ${auth.accessToken}` } : {}),
    ...extra
  };
}

async function handle(res) {
  const text = await res.text();
  let body = null;
  try { body = text ? JSON.parse(text) : null; } catch { body = text; }
  if (!res.ok) {
    if (res.status === 401) {
      clearAuth();
      throw new Error('Session expired. Please log in again.');
    }
    const msg = (body && (body.error || body.message || body.detail)) || (typeof body === 'string' ? body : null) || `Request failed (${res.status})`;
    throw new Error(msg);
  }
  return body;
}

export async function post(path, body, extraHeaders = {}) {
  return handle(await fetch(path, { method: 'POST', headers: headers(extraHeaders), body: JSON.stringify(body) }));
}
export async function get(path) {
  return handle(await fetch(path, { headers: headers() }));
}
export async function postMultipart(path, formData) {
  const auth = readAuth();
  const h = auth?.accessToken ? { Authorization: `Bearer ${auth.accessToken}` } : {};
  return handle(await fetch(path, { method: 'POST', headers: h, body: formData }));
}
export async function del(path) {
  return handle(await fetch(path, { method: 'DELETE', headers: headers() }));
}
