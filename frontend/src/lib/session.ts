/**
 * sessionStorage-backed JWT session. Minimal data only: token, expiry, and
 * an identifier. Role is NEVER stored/trusted — it is re-fetched from /api/auth/me.
 */
export const UNAUTHORIZED_EVENT = 'sms:unauthorized';

const TOKEN_KEY = 'sms.auth.token';
const EXPIRES_AT_KEY = 'sms.auth.expiresAt';
const USER_ID_KEY = 'sms.auth.userId';
const USERNAME_KEY = 'sms.auth.username';

export interface SessionData {
  token: string;
  expiresAt: number;
  userId: number | null;
  username: string | null;
}

export function saveSession(data: SessionData): void {
  sessionStorage.setItem(TOKEN_KEY, data.token);
  sessionStorage.setItem(EXPIRES_AT_KEY, String(data.expiresAt));
  sessionStorage.setItem(USER_ID_KEY, data.userId == null ? '' : String(data.userId));
  sessionStorage.setItem(USERNAME_KEY, data.username ?? '');
}

export function getSession(): SessionData | null {
  const token = sessionStorage.getItem(TOKEN_KEY);
  const expiresRaw = sessionStorage.getItem(EXPIRES_AT_KEY);
  if (!token || !expiresRaw) return null;
  const expiresAt = Number(expiresRaw);
  if (!Number.isFinite(expiresAt)) {
    clearSession();
    return null;
  }
  if (isExpired(expiresAt)) {
    clearSession();
    return null;
  }
  const idRaw = sessionStorage.getItem(USER_ID_KEY);
  return {
    token,
    expiresAt,
    userId: idRaw ? Number(idRaw) : null,
    username: sessionStorage.getItem(USERNAME_KEY) || null,
  };
}

export function isExpired(expiresAt: number): boolean {
  return Date.now() >= expiresAt;
}

/** Returns a usable token or null; expired sessions are cleared. */
export function getValidToken(): string | null {
  return getSession()?.token ?? null;
}

export function clearSession(): void {
  [TOKEN_KEY, EXPIRES_AT_KEY, USER_ID_KEY, USERNAME_KEY].forEach((k) => sessionStorage.removeItem(k));
}

export function hasStoredToken(): boolean {
  return Boolean(sessionStorage.getItem(TOKEN_KEY));
}

export function notifyUnauthorized(): void {
  window.dispatchEvent(new CustomEvent(UNAUTHORIZED_EVENT));
}
