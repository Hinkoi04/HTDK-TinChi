import React, { useState } from 'react';
import { Login, authService, type LoginResponseData } from './modules/auth';

const AUTH_STORAGE_KEY = 'uniportal_auth';

function getStoredAuth(): LoginResponseData | null {
  try {
    const raw = localStorage.getItem(AUTH_STORAGE_KEY);
    return raw ? (JSON.parse(raw) as LoginResponseData) : null;
  } catch {
    return null;
  }
}

function App() {
  const [authData, setAuthData] = useState<LoginResponseData | null>(() => getStoredAuth());
  const [isLoggingOut, setIsLoggingOut] = useState(false);

  function handleLogin(data: LoginResponseData) {
    localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(data));
    setAuthData(data);
  }

  async function handleLogout() {
    setIsLoggingOut(true);
    try {
      if (authData?.refreshToken) {
        await authService.logout(authData.refreshToken);
      }
    } catch {
      // Vẫn xóa phiên đăng nhập phía client nếu gọi API thu hồi token thất bại
    } finally {
      localStorage.removeItem(AUTH_STORAGE_KEY);
      setAuthData(null);
      setIsLoggingOut(false);
    }
  }

  // Hiển thị màn hình sau khi đăng nhập thành công
  if (authData) {
    const { user, mustChangePassword } = authData;
    return (
      <div style={{
        minHeight: '100vh',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        background: '#f8fafc',
        fontFamily: '-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif'
      }}>
        <div style={{
          background: '#ffffff',
          padding: '36px 44px',
          borderRadius: '16px',
          border: '1px solid #e2e8f0',
          boxShadow: '0 10px 25px -5px rgba(15, 23, 42, 0.08)',
          textAlign: 'center',
          maxWidth: '440px',
          width: '90%'
        }}>
          <div style={{
            fontSize: '48px',
            marginBottom: '16px'
          }}>🎓</div>
          <h2 style={{ color: '#0f172a', margin: '0 0 8px 0', fontSize: '22px' }}>
            Đăng nhập thành công!
          </h2>
          <p style={{ color: '#64748b', margin: '0 0 16px 0', fontSize: '14px', lineHeight: 1.5 }}>
            Chào mừng <strong>{user.fullName}</strong> đến với Cổng Thông Tin & Đăng Ký Học Phần UniPortal.
          </p>
          <div style={{
            background: '#f8fafc',
            border: '1px solid #e2e8f0',
            borderRadius: '10px',
            padding: '12px 16px',
            marginBottom: '20px',
            textAlign: 'left',
            fontSize: '13px',
            color: '#334155',
            lineHeight: 1.6
          }}>
            <div><strong>Tài khoản:</strong> {user.username}</div>
            {user.studentId && <div><strong>Mã sinh viên:</strong> {user.studentId}</div>}
            <div><strong>Vai trò:</strong> {user.role}</div>
          </div>
          {mustChangePassword && (
            <p style={{
              background: '#fffbeb',
              border: '1px solid #fde68a',
              color: '#92400e',
              padding: '8px 12px',
              borderRadius: '8px',
              fontSize: '12.5px',
              margin: '0 0 16px 0'
            }}>
              Vui lòng đổi mật khẩu mặc định trong lần đăng nhập đầu tiên.
            </p>
          )}
          <button
            type="button"
            disabled={isLoggingOut}
            onClick={handleLogout}
            style={{
              padding: '10px 24px',
              background: '#2563eb',
              color: '#ffffff',
              border: 'none',
              borderRadius: '8px',
              fontWeight: 600,
              fontSize: '14px',
              cursor: isLoggingOut ? 'not-allowed' : 'pointer',
              opacity: isLoggingOut ? 0.7 : 1
            }}
          >
            {isLoggingOut ? 'Đang đăng xuất...' : 'Đăng xuất'}
          </button>
        </div>
      </div>
    );
  }

  // Hiển thị module Đăng nhập
  return <Login onLogin={handleLogin} />;
}

export default App;
