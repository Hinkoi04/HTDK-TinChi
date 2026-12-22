const API_BASE_URL = process.env.REACT_APP_API_GATEWAY_URL || '';
export const AUTH_STORAGE_KEY = 'uniportal_auth';

export interface ApiEnvelope<T> {
  code: string;
  message: string;
  data: T;
  timestamp?: string;
  correlationId?: string;
}

interface StoredAuth {
  accessToken: string;
  refreshToken: string;
  tokenType?: string;
  expiresIn?: number;
  mustChangePassword?: boolean;
  user: {
    userId: number;
    username: string;
    fullName: string;
    role: 'STUDENT' | 'ADMIN';
    studentId?: string | null;
  };
}

function readStoredAuth(): StoredAuth | null {
  try {
    const raw = localStorage.getItem(AUTH_STORAGE_KEY);
    return raw ? (JSON.parse(raw) as StoredAuth) : null;
  } catch {
    return null;
  }
}

function writeStoredAuth(auth: StoredAuth | null) {
  if (!auth) {
    localStorage.removeItem(AUTH_STORAGE_KEY);
  } else {
    localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(auth));
  }
}

let refreshPromise: Promise<string | null> | null = null;

async function tryRefreshAccessToken(): Promise<string | null> {
  if (refreshPromise) {
    return refreshPromise;
  }

  refreshPromise = (async () => {
    const current = readStoredAuth();
    if (!current?.refreshToken) {
      return null;
    }

    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken: current.refreshToken }),
      });
      const result = (await response.json().catch(() => null)) as ApiEnvelope<StoredAuth> | null;
      if (!response.ok || !result || result.code !== 'SUCCESS' || !result.data?.accessToken) {
        writeStoredAuth(null);
        return null;
      }
      writeStoredAuth(result.data);
      return result.data.accessToken;
    } catch {
      return null;
    } finally {
      refreshPromise = null;
    }
  })();

  return refreshPromise;
}

export async function apiRequest<T>(
  path: string,
  options: RequestInit = {},
  retryOnUnauthorized = true
): Promise<T> {
  const auth = readStoredAuth();
  const headers = new Headers(options.headers || {});
  if (!headers.has('Content-Type') && options.body) {
    headers.set('Content-Type', 'application/json');
  }
  if (auth?.accessToken && !headers.has('Authorization')) {
    headers.set('Authorization', `Bearer ${auth.accessToken}`);
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers,
  });

  if (response.status === 401 && retryOnUnauthorized && auth?.refreshToken) {
    const newAccessToken = await tryRefreshAccessToken();
    if (newAccessToken) {
      headers.set('Authorization', `Bearer ${newAccessToken}`);
      return apiRequest<T>(path, { ...options, headers }, false);
    }
  }

  const result = (await response.json().catch(() => null)) as ApiEnvelope<T> | null;
  if (!response.ok || !result || result.code !== 'SUCCESS') {
    throw new Error(result?.message || `Yêu cầu thất bại (HTTP ${response.status}).`);
  }

  return result.data;
}
