import type { LoginRequestPayload, LoginResponseData } from '../types/auth.types';

const API_BASE_URL = process.env.REACT_APP_API_GATEWAY_URL || '';

// Service xử lý API xác thực với Backend (API Gateway / Auth Service)
export const authService = {
  // Gửi yêu cầu đăng nhập
  async login(payload: LoginRequestPayload): Promise<LoginResponseData> {
    const response = await fetch(`${API_BASE_URL}/api/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });

    const result = await response.json().catch(() => null);
    if (!response.ok || !result || result.code !== 'SUCCESS') {
      throw new Error(result?.message || 'Đăng nhập không thành công.');
    }
    return result.data;
  },

  // Làm mới token
  async refreshToken(refreshToken: string): Promise<LoginResponseData> {
    const response = await fetch(`${API_BASE_URL}/api/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken })
    });

    const result = await response.json();
    if (!response.ok || result.code !== 'SUCCESS') {
      throw new Error(result.message || 'Làm mới token không thành công.');
    }
    return result.data;
  },

  // Thu hồi token khi đăng xuất
  async logout(refreshToken: string): Promise<void> {
    await fetch(`${API_BASE_URL}/api/auth/logout`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken })
    });
  }
};
