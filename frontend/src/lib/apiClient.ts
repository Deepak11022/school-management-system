import axios, { AxiosError } from 'axios';
import type { ApiErrorBody } from '../types/api';
import { clearSession, getValidToken, hasStoredToken, notifyUnauthorized } from './session';

export class ApiClientError extends Error {
  readonly status: number;
  readonly fieldErrors: Record<string, string>;
  readonly path: string;

  constructor(message: string, status: number, fieldErrors: Record<string, string>, path: string) {
    super(message);
    this.name = 'ApiClientError';
    this.status = status;
    this.fieldErrors = fieldErrors;
    this.path = path;
  }
}

const baseURL = import.meta.env.VITE_API_BASE_URL ?? '';

export const apiClient = axios.create({
  baseURL,
  timeout: 15_000,
  headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
});

function isGuestPath(): boolean {
  const path = window.location.pathname;
  return path.startsWith('/login') || path.startsWith('/register') || path.startsWith('/unauthorized');
}

apiClient.interceptors.request.use((config) => {
  const token = getValidToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiErrorBody>) => {
    const status = error.response?.status ?? 0;
    const body = error.response?.data;
    const fieldErrors = body?.fieldErrors ?? {};
    const path = body?.path ?? '';
    const backendMessage = body?.message?.trim();

    let message: string;
    if (status === 400) message = backendMessage || 'Please check the highlighted fields.';
    else if (status === 401) message = 'Your session has expired. Please sign in again.';
    else if (status === 403) message = 'You do not have permission to do that.';
    else if (status === 404) message = 'The requested resource was not found.';
    else if (status === 409) message = backendMessage || 'This request conflicts with existing data.';
    else if (status >= 500) message = 'The server is temporarily unavailable. Please try again.';
    else if (!status) message = 'Unable to reach the server. Check your connection and try again.';
    else message = backendMessage || error.message || 'Something went wrong.';

    if (status === 401 && hasStoredToken() && !isGuestPath()) {
      clearSession();
      notifyUnauthorized();
      window.location.assign('/login');
    }

    return Promise.reject(new ApiClientError(message, status, fieldErrors, path));
  },
);

/** Readable status label for UI. */
export function statusLabel(status: number): string {
  if (status === 400) return 'Invalid input';
  if (status === 401) return 'Session expired';
  if (status === 403) return 'Access denied';
  if (status === 404) return 'Not found';
  if (status === 409) return 'Conflict';
  if (status >= 500) return 'Server error';
  return 'Request failed';
}

