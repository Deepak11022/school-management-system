import { useCallback, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { authApi } from '../features/auth/authApi';
import { ApiClientError } from '../lib/apiClient';
import { clearSession, getSession, hasStoredToken, saveSession, UNAUTHORIZED_EVENT } from '../lib/session';
import type { LoginRequest, RegisterRequest, UserResponse } from '../types/api';
import { AuthContext } from './authContext';
import type { AuthContextValue, AuthStatus } from './authContext';

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserResponse | null>(null);
  const [status, setStatus] = useState<AuthStatus>('loading');
  const [error, setError] = useState<string | null>(null);

  const clearLocal = useCallback(() => {
    clearSession();
    setUser(null);
    setStatus('unauthenticated');
    setError(null);
  }, []);

  useEffect(() => {
    let active = true;

    async function restore(): Promise<void> {
      if (!hasStoredToken() || !getSession()) {
        if (active) setStatus('unauthenticated');
        return;
      }
      try {
        // Role/authorization always comes from the backend, never browser storage.
        const verified = await authApi.me();
        if (!active) return;
        setUser(verified);
        setStatus('authenticated');
        setError(null);
      } catch (e) {
        if (!active) return;
        if (e instanceof ApiClientError && e.status === 401) {
          clearLocal();
          return;
        }
        // Backend unavailable / transient: recoverable error state, not "authenticated".
        setUser(null);
        setStatus('error');
        setError(e instanceof ApiClientError ? e.message : 'Unable to verify your session. Please retry.');
      }
    }

    void restore();
    return () => {
      active = false;
    };
  }, [clearLocal]);

  useEffect(() => {
    const onUnauthorized = () => clearLocal();
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized);
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized);
  }, [clearLocal]);

  // Expire in-flight sessions in this tab.
  useEffect(() => {
    const timer = window.setInterval(() => {
      if (status === 'authenticated' && !getSession()) clearLocal();
    }, 30_000);
    return () => window.clearInterval(timer);
  }, [status, clearLocal]);

  const login = useCallback(
    async (data: LoginRequest) => {
      setError(null);
      try {
        const response = await authApi.login(data);
        saveSession({
          token: response.token,
          expiresAt: Date.now() + response.expiresInMs,
          userId: response.user.id,
          username: response.user.username,
        });
        setUser(response.user);
        setStatus('authenticated');
      } catch (e) {
        const message = e instanceof ApiClientError ? e.message : 'Sign in failed. Please try again.';
        setError(message);
        throw e;
      }
    },
    [],
  );

  const register = useCallback(
    async (data: RegisterRequest) => {
      setError(null);
      try {
        return await authApi.register(data);
      } catch (e) {
        const message = e instanceof ApiClientError ? e.message : 'Registration failed. Please try again.';
        setError(message);
        throw e;
      }
    },
    [],
  );

  const logout = useCallback(async () => {
    try {
      await authApi.logout();
    } catch {
      // Always clear the local session even if the backend call fails.
    } finally {
      clearLocal();
    }
  }, [clearLocal]);

  const value = useMemo<AuthContextValue>(
    () => ({ user, status, error, login, register, logout }),
    [user, status, error, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
