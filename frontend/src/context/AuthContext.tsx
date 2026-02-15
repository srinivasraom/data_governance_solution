import React, { createContext, useContext, useState, useEffect, useCallback, useRef } from 'react';
import { api } from '../services/api';
import type { AuthContextType, User, LoginRequest, LoginResponse } from '../types/auth';

const SESSION_TIMEOUT_MS = 15 * 60 * 1000; // 15 minutes
const SESSION_WARNING_MS = 2 * 60 * 1000; // 2 minutes before timeout

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};

interface AuthProviderProps {
  children: React.ReactNode;
}

export const AuthProvider: React.FC<AuthProviderProps> = ({ children }) => {
  const [user, setUser] = useState<User | null>(() => {
    const stored = localStorage.getItem('user');
    return stored ? JSON.parse(stored) : null;
  });

  const [token, setToken] = useState<string | null>(() => {
    return localStorage.getItem('token');
  });

  const [isLoading, setIsLoading] = useState(true);
  const [lastActivity, setLastActivity] = useState<number>(Date.now());
  const sessionTimeoutRef = useRef<number | null>(null);
  const lastActivityRef = useRef<number>(Date.now());

  const clearSession = useCallback(() => {
    setUser(null);
    setToken(null);
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    sessionStorage.clear();

    if (sessionTimeoutRef.current) {
      clearTimeout(sessionTimeoutRef.current);
    }
  }, []);

  const resetSessionTimeout = useCallback(() => {
    const now = Date.now();
    lastActivityRef.current = now;
    setLastActivity(now);

    if (sessionTimeoutRef.current) {
      clearTimeout(sessionTimeoutRef.current);
    }

    if (token) {
      sessionTimeoutRef.current = window.setTimeout(() => {
        console.log('Session timeout - logging out');
        clearSession();
        window.location.href = '/login?reason=timeout';
      }, SESSION_TIMEOUT_MS);
    }
  }, [token, clearSession]);

  const extendSession = useCallback(() => {
    resetSessionTimeout();
  }, [resetSessionTimeout]);

  const refreshSession = useCallback(() => {
    resetSessionTimeout();
  }, [resetSessionTimeout]);

  const login = useCallback(async (credentials: LoginRequest) => {
    setIsLoading(true);
    try {
      const response = await api.post<LoginResponse>('/auth/login', credentials);
      const { token: newToken, user: newUser } = response.data;

      setToken(newToken);
      setUser(newUser);
      localStorage.setItem('token', newToken);
      localStorage.setItem('user', JSON.stringify(newUser));

      resetSessionTimeout();
    } finally {
      setIsLoading(false);
    }
  }, [resetSessionTimeout]);

  const logout = useCallback(() => {
    api.post('/auth/logout').catch(() => {
      // Ignore logout API errors
    });
    clearSession();
  }, [clearSession]);

  // Initialize session on mount
  useEffect(() => {
    const initSession = async () => {
      if (token) {
        try {
          const response = await api.get<User>('/auth/me');
          setUser(response.data);
          localStorage.setItem('user', JSON.stringify(response.data));
          resetSessionTimeout();
        } catch {
          clearSession();
        }
      }
      setIsLoading(false);
    };

    initSession();
  }, [token, clearSession, resetSessionTimeout]);

  // Track user activity for session timeout
  useEffect(() => {
    if (!token) return;

    const activityEvents = ['mousedown', 'keydown', 'scroll', 'touchstart'];

    const handleActivity = () => {
      const now = Date.now();
      // Only reset if more than 1 second since last reset (debounce)
      if (now - lastActivityRef.current > 1000) {
        refreshSession();
      }
    };

    activityEvents.forEach((event) => {
      window.addEventListener(event, handleActivity, { passive: true });
    });

    return () => {
      activityEvents.forEach((event) => {
        window.removeEventListener(event, handleActivity);
      });
    };
  }, [token, refreshSession]);

  const value: AuthContextType = {
    user,
    token,
    isAuthenticated: !!token && !!user,
    isLoading,
    login,
    logout,
    refreshSession,
    extendSession,
    lastActivity,
    sessionTimeout: SESSION_TIMEOUT_MS,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export default AuthContext;
