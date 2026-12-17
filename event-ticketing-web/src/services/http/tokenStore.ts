import type { AuthSession } from '../../types/auth';

const STORAGE_KEY = 'ticketing_auth_session';

function decodeJwtPayload(token: string): { sub?: string; role?: string } | null {
  try {
    const parts = token.split('.');
    if (parts.length !== 3) return null;
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=');
    const json = atob(padded);
    return JSON.parse(json) as { sub?: string; role?: string };
  } catch {
    return null;
  }
}

export const tokenStore = {
  getSession(): AuthSession | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      if (!raw) return null;
      return JSON.parse(raw) as AuthSession;
    } catch {
      return null;
    }
  },

  getAccessToken(): string | null {
    return this.getSession()?.accessToken ?? null;
  },

  setSession(session: AuthSession): void {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(session));
  },

  setRawToken(token: string): AuthSession {
    const trimmed = token.replace(/^Bearer\s+/i, '').trim();
    const payload = decodeJwtPayload(trimmed);
    const session: AuthSession = {
      accessToken: trimmed,
      userId: payload?.sub || 'custom-token-user',
      role: (payload?.role || 'USER').toUpperCase(),
    };
    this.setSession(session);
    return session;
  },

  clear(): void {
    sessionStorage.removeItem(STORAGE_KEY);
  },
};
