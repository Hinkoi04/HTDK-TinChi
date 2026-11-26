// Định nghĩa các interface và kiểu dữ liệu cho module Auth
export interface UserSummary {
  userId: number;
  username: string;
  fullName: string;
  role: 'STUDENT' | 'ADMIN';
  studentId?: string | null;
}

export interface LoginResponseData {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  mustChangePassword: boolean;
  user: UserSummary;
}

export interface LoginRequestPayload {
  username: string;
  password: string;
}
