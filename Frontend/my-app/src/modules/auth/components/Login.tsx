import { useState, type FormEvent } from 'react';
import { ArrowRight, Eye, EyeOff, GraduationCap, Wand2 } from 'lucide-react';
import { authService } from '../services/authService';
import type { LoginResponseData } from '../types/auth.types';
import './Login.css';

export default function Login({ onLogin }: { onLogin: (data: LoginResponseData) => void }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [help, setHelp] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const trimmedUsername = username.trim();
    if (!trimmedUsername || !password) {
      setError('Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.');
      return;
    }

    setIsSubmitting(true);
    setError('');

    try {
      const data = await authService.login({
        username: trimmedUsername,
        password,
      });
      setPassword('');
      onLogin(data);
    } catch (err) {
      if (err instanceof Error) {
        if (err.message === 'Failed to fetch') {
          setError('Không thể kết nối đến máy chủ xác thực. Vui lòng kiểm tra kết nối và thử lại.');
        } else {
          setError(err.message);
        }
      } else {
        setError('Đăng nhập không thành công.');
      }
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <div className="login-page">
      <div className="login-brand">
        <span className="brand-logo" aria-hidden="true">
          <GraduationCap size={24} strokeWidth={1.8} />
        </span>
        <span>
          UniPortal
          <small>CỔNG THÔNG TIN SINH VIÊN</small>
        </span>
      </div>

      <main className="login-card">
        <div className="login-heading">
          <span className="login-eyebrow">CHÀO MỪNG BẠN TRỞ LẠI</span>
          <h1>Đăng nhập sinh viên</h1>
        </div>

        <form onSubmit={submit}>
          <label htmlFor="student-id">Tên đăng nhập</label>
          <input
            id="student-id"
            type="text"
            name="username"
            autoComplete="username"
            placeholder="Nhập tên đăng nhập (vd: student1)"
            value={username}
            onChange={(e) => {
              setUsername(e.target.value);
              setError('');
            }}
            disabled={isSubmitting}
            required
            aria-describedby={error ? 'login-error' : undefined}
          />

          <div className="password-label">
            <label htmlFor="password">Mật khẩu</label>
            <button type="button" onClick={() => setHelp(!help)}>
              Quên mật khẩu?
            </button>
          </div>

          <div className="password-field">
            <input
              id="password"
              name="password"
              autoComplete="current-password"
              type={showPassword ? 'text' : 'password'}
              placeholder="Nhập mật khẩu"
              value={password}
              onChange={(e) => {
                setPassword(e.target.value);
                setError('');
              }}
              disabled={isSubmitting}
              required
              aria-describedby={error ? 'login-error' : undefined}
            />
            <button
              type="button"
              aria-label={showPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
              aria-pressed={showPassword}
              onClick={() => setShowPassword(!showPassword)}
            >
              {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
              <span>{showPassword ? 'Ẩn' : 'Hiện'}</span>
            </button>
          </div>

          {help && (
            <p className="login-help" role="status">
              Vui lòng liên hệ Phòng Đào tạo để được hỗ trợ đặt lại mật khẩu.
            </p>
          )}
          {error && (
            <p id="login-error" className="login-error" role="alert">
              {error}
            </p>
          )}

          <button className="primary-button login-submit" type="submit" disabled={isSubmitting}>
            {isSubmitting ? (
              'Đang đăng nhập...'
            ) : (
              <>
                <span>Đăng nhập</span>
                <ArrowRight size={16} aria-hidden="true" />
              </>
            )}
          </button>
        </form>

        <div className="demo-account">
          <div>
            <strong>Tài khoản trải nghiệm</strong>
            <span>
              student1 <i>/</i> password123
            </span>
          </div>
          <button
            type="button"
            disabled={isSubmitting}
            onClick={() => {
              setUsername('student1');
              setPassword('password123');
              setError('');
            }}
          >
            <Wand2 size={14} aria-hidden="true" />
            <span>Điền mẫu</span>
          </button>
        </div>
      </main>

      <div className="login-footer">© 2026 UniPortal · Hệ thống Đăng ký Tín chỉ</div>
    </div>
  );
}
