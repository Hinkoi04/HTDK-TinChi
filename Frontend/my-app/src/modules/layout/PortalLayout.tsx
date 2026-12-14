import React, { useEffect, useRef, useState } from 'react';
import {
  BookOpen,
  ChevronDown,
  Clock,
  GraduationCap,
  KeyRound,
  LayoutDashboard,
  LogOut,
  Menu,
  PanelLeftClose,
  PanelLeftOpen,
  ShieldCheck,
  User,
  X,
} from 'lucide-react';
// Nếu file nằm tại: src/modules/auth/types/auth.types.ts
import type { UserSummary } from '../auth/types/auth.types'; import './PortalLayout.css';

export type NavTab = 'overview' | 'register' | 'requests' | 'admin';

interface PortalLayoutProps {
  user: UserSummary;
  activeTab: NavTab;
  onSelectTab: (tab: NavTab) => void;
  onOpenProfile: () => void;
  onOpenChangePassword: () => void;
  onLogout: () => void;
  isLoggingOut: boolean;
  children: React.ReactNode;
}

const NAV_ITEMS: Array<{
  id: NavTab;
  label: string;
  icon: React.ComponentType<{ size?: number; strokeWidth?: number }>;
  adminOnly?: boolean;
}> = [
    { id: 'overview', label: 'Tổng quan', icon: LayoutDashboard },
    { id: 'register', label: 'Đăng ký học phần', icon: BookOpen },
    { id: 'requests', label: 'Trạng thái yêu cầu', icon: Clock },
    { id: 'admin', label: 'Quản lý lớp học phần', icon: ShieldCheck, adminOnly: true },
  ];

export default function PortalLayout({
  user,
  activeTab,
  onSelectTab,
  onOpenProfile,
  onOpenChangePassword,
  onLogout,
  isLoggingOut,
  children,
}: PortalLayoutProps) {
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [userMenuOpen, setUserMenuOpen] = useState(false);
  const userMenuRef = useRef<HTMLDivElement>(null);

  const visibleNavItems = NAV_ITEMS.filter((item) => !item.adminOnly || user.role === 'ADMIN');
  const currentTitle = visibleNavItems.find((item) => item.id === activeTab)?.label || 'UniPortal';
  const userInitial = (user.fullName || user.username || 'U').trim().charAt(0).toUpperCase();

  useEffect(() => {
    function handleOutsideClick(event: MouseEvent) {
      if (userMenuRef.current && !userMenuRef.current.contains(event.target as Node)) {
        setUserMenuOpen(false);
      }
    }
    document.addEventListener('mousedown', handleOutsideClick);
    return () => document.removeEventListener('mousedown', handleOutsideClick);
  }, []);

  function handleNavClick(tab: NavTab) {
    onSelectTab(tab);
    setMobileMenuOpen(false);
  }

  return (
    <div className={`portal-shell ${sidebarCollapsed ? 'is-collapsed' : ''}`}>
      {mobileMenuOpen && (
        <div
          className="portal-backdrop"
          aria-hidden="true"
          onClick={() => setMobileMenuOpen(false)}
        />
      )}

      <aside
        className={`portal-sidebar ${sidebarCollapsed ? 'is-collapsed' : ''} ${mobileMenuOpen ? 'is-mobile-open' : ''
          }`}
        aria-label="Điều hướng chính"
      >
        <div className="sidebar-brand">
          <div className="sidebar-brand-mark" aria-hidden="true">
            <GraduationCap size={20} strokeWidth={1.8} />
          </div>
          {!sidebarCollapsed && (
            <div className="sidebar-brand-text">
              <strong>UniPortal</strong>
              <span>ĐĂNG KÝ TÍN CHỈ</span>
            </div>
          )}
          <button
            type="button"
            className="sidebar-mobile-close"
            aria-label="Đóng thanh điều hướng"
            onClick={() => setMobileMenuOpen(false)}
          >
            <X size={18} />
          </button>
        </div>

        <nav className="sidebar-nav">
          {visibleNavItems.map((item) => {
            const Icon = item.icon;
            const isActive = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                className={`sidebar-nav-item ${isActive ? 'is-active' : ''}`}
                title={sidebarCollapsed ? item.label : undefined}
                aria-current={isActive ? 'page' : undefined}
                onClick={() => handleNavClick(item.id)}
              >
                <Icon size={18} strokeWidth={1.8} />
                {!sidebarCollapsed && <span>{item.label}</span>}
              </button>
            );
          })}
        </nav>

        <div className="sidebar-footer">
          {!sidebarCollapsed && (
            <div className="sidebar-meta">
              <span>{user.role === 'ADMIN' ? 'Quản trị viên' : 'Sinh viên'}</span>
              <strong>{user.studentId || user.username}</strong>
            </div>
          )}
        </div>
      </aside>

      <div className="portal-workspace">
        <header className="portal-header">
          <div className="header-left">
            <button
              type="button"
              className="header-toggle-desktop"
              aria-label={sidebarCollapsed ? 'Mở rộng thanh bên' : 'Thu gọn thanh bên'}
              onClick={() => setSidebarCollapsed((prev) => !prev)}
            >
              {sidebarCollapsed ? <PanelLeftOpen size={18} /> : <PanelLeftClose size={18} />}
            </button>
            <button
              type="button"
              className="header-toggle-mobile"
              aria-label="Mở menu điều hướng"
              onClick={() => setMobileMenuOpen(true)}
            >
              <Menu size={20} />
            </button>
            <h1 className="header-page-title">{currentTitle}</h1>
          </div>

          <div className="header-right">
            <span className="header-greeting">
              Xin chào, <strong>{user.fullName}</strong>
            </span>

            <div
              ref={userMenuRef}
              className={`header-user-menu ${userMenuOpen ? 'is-open' : ''}`}
              onMouseEnter={() => setUserMenuOpen(true)}
              onMouseLeave={() => setUserMenuOpen(false)}
            >
              <button
                type="button"
                className="header-user-trigger"
                aria-haspopup="menu"
                aria-expanded={userMenuOpen}
                aria-label="Tùy chọn tài khoản"
                onClick={() => setUserMenuOpen((prev) => !prev)}
              >
                <span className="user-avatar" aria-hidden="true">
                  {userInitial}
                </span>
                <ChevronDown size={15} className="user-chevron" aria-hidden="true" />
              </button>

              <div className="header-user-dropdown" role="menu">
                <div className="dropdown-user-summary">
                  <strong>{user.fullName}</strong>
                  <span>{user.studentId ? `${user.username} · ${user.studentId}` : user.username}</span>
                </div>
                <button
                  type="button"
                  role="menuitem"
                  className="dropdown-item"
                  onClick={() => {
                    setUserMenuOpen(false);
                    onOpenProfile();
                  }}
                >
                  <User size={15} />
                  <span>Thông tin cá nhân</span>
                </button>
                <button
                  type="button"
                  role="menuitem"
                  className="dropdown-item"
                  onClick={() => {
                    setUserMenuOpen(false);
                    onOpenChangePassword();
                  }}
                >
                  <KeyRound size={15} />
                  <span>Đổi mật khẩu</span>
                </button>
                <button
                  type="button"
                  role="menuitem"
                  className="dropdown-item is-danger"
                  disabled={isLoggingOut}
                  onClick={() => {
                    setUserMenuOpen(false);
                    onLogout();
                  }}
                >
                  <LogOut size={15} />
                  <span>{isLoggingOut ? 'Đang đăng xuất...' : 'Đăng xuất'}</span>
                </button>
              </div>
            </div>
          </div>
        </header>

        <main className="portal-main">{children}</main>
      </div>
    </div>
  );
}
