export type Role = 'FRONT_DESK' | 'NURSE' | 'DOCTOR' | 'ADMIN';

export interface User {
  id: string;
  username: string;
  fullName: string;
  role: Role;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  expiresIn: number;
  user: User;
}

export interface AuthState {
  user: User | null;
  token: string | null;
  isAuthenticated: boolean;
  isLoading: boolean;
}

export interface AuthContextType extends AuthState {
  login: (credentials: LoginRequest) => Promise<void>;
  logout: () => void;
  refreshSession: () => void;
  extendSession: () => void;
  lastActivity: number;
  sessionTimeout: number;
}
