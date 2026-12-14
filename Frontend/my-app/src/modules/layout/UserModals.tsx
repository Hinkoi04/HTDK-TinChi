import React, { useState, type FormEvent } from 'react';
import { KeyRound, ShieldAlert, User, X } from 'lucide-react';
import type { UserSummary } from '../auth/types/auth.types';
import './PortalViews.css';

interface ProfileModalProps {
  user: UserSummary;
  onClose: () => void;
}

export function ProfileModal({ user, onClose }: ProfileModalProps) {
  return (
    <div className="modal-overlay" role="dialog" aria-modal="true" aria-labelledby="profile-modal-title">
      <div className="square-modal">
        <div className="modal-header">
          <div className="modal-title-group">
            <User size={18} />
            <h2 id="profile-modal-title">Thông tin cá nhân</h2>
          </div>
          <button type="button" className="icon-close-btn" aria-label="Đóng" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        <div className="modal-body">
          <div className="profile-grid">
            <div className="profile-field">
              <span>Họ và tên</span>
              <strong>{user.fullName}</strong>
            </div>
            <div className="profile-field">
              <span>Tên đăng nhập</span>
              <strong>{user.username}</strong>
            </div>
            <div className="profile-field">
              <span>Mã sinh viên</span>
              <strong>{user.studentId || 'Không áp dụng'}</strong>
            </div>
            <div className="profile-field">
              <span>Vai trò hệ thống</span>
              <strong>{user.role === 'ADMIN' ? 'Quản trị viên' : 'Sinh viên'}</strong>
            </div>
            <div className="profile-field">
              <span>ID tài khoản</span>
              <strong>#{user.userId}</strong>
            </div>
          </div>
        </div>

        <div className="modal-footer">
          <button type="button" className="btn-primary-square" onClick={onClose}>
            Đóng
          </button>
        </div>
      </div>
    </div>
  );
}

interface ChangePasswordModalProps {
  onClose: () => void;
}

export function ChangePasswordModal({ onClose }: ChangePasswordModalProps) {
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [feedback, setFeedback] = useState<{ type: 'error' | 'info'; message: string } | null>(null);

  function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!currentPassword || !newPassword || !confirmPassword) {
      setFeedback({ type: 'error', message: 'Vui lòng nhập đầy đủ các trường mật khẩu.' });
      return;
    }
    if (newPassword.length < 6) {
      setFeedback({ type: 'error', message: 'Mật khẩu mới phải có ít nhất 6 ký tự.' });
      return;
    }
    if (newPassword !== confirmPassword) {
      setFeedback({ type: 'error', message: 'Mật khẩu xác nhận không khớp.' });
      return;
    }

    setFeedback({
      type: 'info',
      message: 'Backend hiện chỉ hỗ trợ đặt lại mật khẩu qua Quản trị viên (Phòng Đào tạo).',
    });
  }

  return (
    <div className="modal-overlay" role="dialog" aria-modal="true" aria-labelledby="pwd-modal-title">
      <div className="square-modal">
        <div className="modal-header">
          <div className="modal-title-group">
            <KeyRound size={18} />
            <h2 id="pwd-modal-title">Đổi mật khẩu</h2>
          </div>
          <button type="button" className="icon-close-btn" aria-label="Đóng" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="modal-body">
            <div className="form-stack">
              <div className="form-group">
                <label htmlFor="current-password">Mật khẩu hiện tại</label>
                <input
                  id="current-password"
                  type="password"
                  value={currentPassword}
                  onChange={(e) => {
                    setCurrentPassword(e.target.value);
                    setFeedback(null);
                  }}
                  placeholder="Nhập mật khẩu hiện tại"
                />
              </div>
              <div className="form-group">
                <label htmlFor="new-password">Mật khẩu mới</label>
                <input
                  id="new-password"
                  type="password"
                  value={newPassword}
                  onChange={(e) => {
                    setNewPassword(e.target.value);
                    setFeedback(null);
                  }}
                  placeholder="Tối thiểu 6 ký tự"
                />
              </div>
              <div className="form-group">
                <label htmlFor="confirm-password">Xác nhận mật khẩu mới</label>
                <input
                  id="confirm-password"
                  type="password"
                  value={confirmPassword}
                  onChange={(e) => {
                    setConfirmPassword(e.target.value);
                    setFeedback(null);
                  }}
                  placeholder="Nhập lại mật khẩu mới"
                />
              </div>

              {feedback && (
                <div className={`inline-banner ${feedback.type === 'error' ? 'is-error' : 'is-info'}`} role="alert">
                  <ShieldAlert size={16} />
                  <span>{feedback.message}</span>
                </div>
              )}
            </div>
          </div>

          <div className="modal-footer">
            <button type="button" className="btn-ghost-square" onClick={onClose}>
              Hủy
            </button>
            <button type="submit" className="btn-primary-square">
              Cập nhật mật khẩu
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
