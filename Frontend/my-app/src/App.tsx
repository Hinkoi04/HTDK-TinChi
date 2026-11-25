import React, { useState } from 'react';
import { Login } from './modules/auth';

function App() {
  const [isAuthenticated, setIsAuthenticated] = useState<boolean>(false);

  // Hiển thị màn hình sau khi đăng nhập thành công
  if (isAuthenticated) {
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
          <p style={{ color: '#64748b', margin: '0 0 24px 0', fontSize: '14px', lineHeight: 1.5 }}>
            Chào mừng bạn đến với Cổng Thông Tin & Đăng Ký Học Phần UniPortal.
          </p>
          <button
            type="button"
            onClick={() => setIsAuthenticated(false)}
            style={{
              padding: '10px 24px',
              background: '#2563eb',
              color: '#ffffff',
              border: 'none',
              borderRadius: '8px',
              fontWeight: 600,
              fontSize: '14px',
              cursor: 'pointer'
            }}
          >
            Đăng xuất
          </button>
        </div>
      </div>
    );
  }

  // Hiển thị module Đăng nhập
  return <Login onLogin={() => setIsAuthenticated(true)} />;
}

export default App;
