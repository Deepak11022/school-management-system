import { apiClient } from '../../lib/apiClient';
import type { AuthResponse, LoginRequest, RegisterRequest, UserResponse } from './authTypes';

export const authApi = {
  async login(data: LoginRequest): Promise<AuthResponse> {
    const { data: response } = await apiClient.post<AuthResponse>('/api/auth/login', data);
    return response;
  },

  /** Public registration creates STUDENT only; response is a UserResponse (no token). */
  async register(data: RegisterRequest): Promise<UserResponse> {
    const { data: response } = await apiClient.post<UserResponse>('/api/auth/register', data);
    return response;
  },

  async me(): Promise<UserResponse> {
    const { data } = await apiClient.get<UserResponse>('/api/auth/me');
    return data;
  },

  async logout(): Promise<void> {
    await apiClient.post('/api/auth/logout');
  },
};
