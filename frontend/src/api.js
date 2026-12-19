const AUTH_KEY = 'fitloop.auth';
const AVATAR_KEY = 'fitloop.avatar';
const avatarStore = sessionStorage;

export function readAuth() {
  try {
    return JSON.parse(localStorage.getItem(AUTH_KEY) || 'null');
  } catch {
    return null;
  }
}

export function saveAuth(auth) {
  localStorage.setItem(AUTH_KEY, JSON.stringify(auth));
}

export function clearAuth() {
  localStorage.removeItem(AUTH_KEY);
}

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
  const body = text ? JSON.parse(text) : null;
  if (!res.ok) {
    throw new Error(body?.error || body?.message || `Request failed (${res.status})`);
  }
  return body;
}

export async function post(path, body, extraHeaders = {}) {
  return handle(await fetch(path, {
    method: 'POST',
    headers: headers(extraHeaders),
    body: JSON.stringify(body)
  }));
}

export async function get(path) {
  return handle(await fetch(path, { headers: headers() }));
}

export async function postMultipart(path, formData) {
  const auth = readAuth();
  return handle(await fetch(path, {
    method: 'POST',
    headers: {
      ...(auth?.accessToken ? { Authorization: `Bearer ${auth.accessToken}` } : {})
    },
    body: formData
  }));
}

export function readAvatar() {
  try {
    return JSON.parse(avatarStore.getItem(AVATAR_KEY) || 'null');
  } catch {
    return null;
  }
}

export function saveAvatar(avatar) {
  avatarStore.setItem(AVATAR_KEY, JSON.stringify(avatar));
}

export function clearAvatar() {
  avatarStore.removeItem(AVATAR_KEY);
}

export async function del(path) {
  return handle(await fetch(path, { method: 'DELETE', headers: headers() }));
}
