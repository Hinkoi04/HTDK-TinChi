import React, { useState } from 'react';
import { Login, authService, type LoginResponseData } from './modules/auth';
import PortalLayout, { type NavTab } from './modules/layout/PortalLayout';
import OverviewView from './modules/layout/OverviewView';
import { ChangePasswordModal, ProfileModal } from './modules/layout/UserModals';
import CourseRegistrationView from './modules/course/components/CourseRegistrationView';
import AdminSectionsView from './modules/course/components/AdminSectionsView';
import RequestHistoryView from './modules/enrollment/components/RequestHistoryView';
import type { EnrollmentStatusItem } from './modules/enrollment/types/enrollment.types';
import { AUTH_STORAGE_KEY } from './shared/api/apiClient';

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
  const [activeTab, setActiveTab] = useState<NavTab>('overview');
  const [isLoggingOut, setIsLoggingOut] = useState(false);
  const [showProfileModal, setShowProfileModal] = useState(false);
  const [showPasswordModal, setShowPasswordModal] = useState(false);
  const [trackedRequests, setTrackedRequests] = useState<EnrollmentStatusItem[]>([]);

  function handleLogin(data: LoginResponseData) {
    localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(data));
    setAuthData(data);
    setActiveTab('overview');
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
      setTrackedRequests([]);
      setShowProfileModal(false);
      setShowPasswordModal(false);
      setIsLoggingOut(false);
    }
  }

  function handleUpsertRequest(item: EnrollmentStatusItem) {
    setTrackedRequests((prev) => {
      const idx = prev.findIndex((existing) => existing.requestId === item.requestId);
      if (idx === -1) {
        return [item, ...prev];
      }
      const next = [...prev];
      next[idx] = item;
      return next;
    });
  }

  if (!authData) {
    return <Login onLogin={handleLogin} />;
  }

  return (
    <>
      <PortalLayout
        user={authData.user}
        activeTab={activeTab}
        onSelectTab={setActiveTab}
        onOpenProfile={() => setShowProfileModal(true)}
        onOpenChangePassword={() => setShowPasswordModal(true)}
        onLogout={handleLogout}
        isLoggingOut={isLoggingOut}
      >
        {activeTab === 'overview' && (
          <OverviewView
            user={authData.user}
            mustChangePassword={authData.mustChangePassword}
            trackedRequests={trackedRequests}
            onNavigate={setActiveTab}
          />
        )}
        {activeTab === 'register' && (
          <CourseRegistrationView
            isStudent={authData.user.role === 'STUDENT'}
            onTrackRequest={handleUpsertRequest}
          />
        )}
        {activeTab === 'requests' && (
          <RequestHistoryView
            items={trackedRequests}
            onUpsertItem={handleUpsertRequest}
          />
        )}
        {activeTab === 'admin' && authData.user.role === 'ADMIN' && <AdminSectionsView />}
      </PortalLayout>

      {showProfileModal && (
        <ProfileModal user={authData.user} onClose={() => setShowProfileModal(false)} />
      )}
      {showPasswordModal && (
        <ChangePasswordModal onClose={() => setShowPasswordModal(false)} />
      )}
    </>
  );
}

export default App;
