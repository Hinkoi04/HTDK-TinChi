import React from 'react';
import { ArrowRight, BookOpen, Clock, ShieldCheck, UserCheck } from 'lucide-react';
import type { UserSummary } from '../auth/types/auth.types';
import type { EnrollmentStatusItem } from '../enrollment/types/enrollment.types';
import type { NavTab } from './PortalLayout';
import './PortalViews.css';

interface OverviewViewProps {
  user: UserSummary;
  mustChangePassword: boolean;
  trackedRequests: EnrollmentStatusItem[];
  onNavigate: (tab: NavTab) => void;
}

export default function OverviewView({
  user,
  mustChangePassword,
  trackedRequests,
  onNavigate,
}: OverviewViewProps) {
  const successCount = trackedRequests.filter((r) => r.status === 'SUCCESS').length;
  const pendingCount = trackedRequests.filter((r) => r.status === 'PENDING').length;

  return (
    <div className="view-stack">
      {mustChangePassword && (
        <div className="inline-banner is-warning" role="status">
          <ShieldCheck size={17} />
          <span>Tài khoản đang sử dụng mật khẩu mặc định. Vui lòng liên hệ Phòng Đào tạo để đổi mật khẩu.</span>
        </div>
      )}

      <div className="stats-grid">
        <div className="square-card stat-card">
          <div>
            <span className="stat-label">Tài khoản đang hoạt động</span>
            <strong className="stat-value">{user.studentId || user.username}</strong>
            <span className="stat-sub">
              {user.fullName} · {user.role === 'ADMIN' ? 'Quản trị viên' : 'Sinh viên'}
            </span>
          </div>
          <div className="stat-icon-box" aria-hidden="true">
            <UserCheck size={20} />
          </div>
        </div>

        <div className="square-card stat-card">
          <div>
            <span className="stat-label">Yêu cầu thành công</span>
            <strong className="stat-value">{successCount}</strong>
            <span className="stat-sub">Trong phiên làm việc hiện tại</span>
          </div>
          <div className="stat-icon-box" aria-hidden="true">
            <BookOpen size={20} />
          </div>
        </div>

        <div className="square-card stat-card">
          <div>
            <span className="stat-label">Đang chờ xử lý</span>
            <strong className="stat-value">{pendingCount}</strong>
            <span className="stat-sub">Tổng {trackedRequests.length} yêu cầu đã gửi</span>
          </div>
          <div className="stat-icon-box" aria-hidden="true">
            <Clock size={20} />
          </div>
        </div>
      </div>

      <section className="square-card">
        <div className="card-header-row">
          <div>
            <h2 className="card-title">Truy cập nhanh</h2>
            <p className="card-subtitle">
              Chọn chức năng bên dưới hoặc sử dụng thanh điều hướng bên trái.
            </p>
          </div>
        </div>

        <div className="toolbar-row">
          <button
            type="button"
            className="btn-primary-square"
            onClick={() => onNavigate('register')}
          >
            <BookOpen size={15} />
            <span>Mở danh sách học phần</span>
            <ArrowRight size={15} />
          </button>

          <button
            type="button"
            className="btn-ghost-square"
            onClick={() => onNavigate('requests')}
          >
            <Clock size={15} />
            <span>Xem trạng thái yêu cầu</span>
          </button>

          {user.role === 'ADMIN' && (
            <button
              type="button"
              className="btn-ghost-square"
              onClick={() => onNavigate('admin')}
            >
              <ShieldCheck size={15} />
              <span>Quản lý lớp học phần</span>
            </button>
          )}
        </div>
      </section>
    </div>
  );
}
