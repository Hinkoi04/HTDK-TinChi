// Định nghĩa các interface và kiểu dữ liệu cho module Auth
export interface UserSummary {
  id: number;
  username: string;
  fullName: string;
  role: 'STUDENT' | 'ADMIN';
  studentId?: string;
}

export interface LoginResponseData {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  mustChangePassword: boolean;
  user: UserSummary;
}

export interface LoginRequestPayload {
  username: string;
  password: string;
}
