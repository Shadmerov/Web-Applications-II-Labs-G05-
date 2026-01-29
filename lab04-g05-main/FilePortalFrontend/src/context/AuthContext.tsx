import { createContext, useContext, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import axios from 'axios';

interface UserInfo {
  authenticated: boolean;
  userId?: string;
  username?: string;
  name?: string;
  email?: string;
  roles?: string[];
  accessToken?: string;
}

interface AuthContextType {
  user: UserInfo | null;
  loading: boolean;
  hasRole: (role: string) => boolean;
  hasAnyRole: (...roles: string[]) => boolean;
  login: () => void;
  logout: () => void;
  refreshUser: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};

interface AuthProviderProps {
  children: ReactNode;
}

export const AuthProvider = ({ children }: AuthProviderProps) => {
  const [user, setUser] = useState<UserInfo | null>(null);
  const [loading, setLoading] = useState(true);

  const fetchUserInfo = async () => {
    try {
      const response = await axios.get<UserInfo>('/api/auth/userinfo', {
        withCredentials: true,
      });
      
      if (response.data.authenticated) {
        setUser(response.data);
      } else {
        setUser(null);
      }
    } catch (error) {
      if (axios.isAxiosError(error) && error.response?.status === 401) {
        // Expected behavior when not logged in
        setUser(null);
      } else {
        console.error('Failed to fetch user info:', error);
        setUser(null);
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchUserInfo();
  }, []);

  const hasRole = (role: string): boolean => {
    return user?.roles?.includes(role) || user?.roles?.includes(`ROLE_${role}`) || false;
  };

  const hasAnyRole = (...roles: string[]): boolean => {
    return roles.some(role => hasRole(role));
  };

  const login = () => {
    // Redirect to Gateway's OAuth2 authorization endpoint
    window.location.href = '/oauth2/authorization/keycloak';
  };

  const logout = async () => {
    try {
      // Redirect to Gateway's logout endpoint (RP-initiated logout)
      // Using absolute URL to bypass Vite proxy and ensure correct port
      window.location.href = 'http://localhost:8080/logout';
    } catch (error) {
      console.error('Logout failed:', error);
    }
  };

  const refreshUser = async () => {
    await fetchUserInfo();
  };

  const value: AuthContextType = {
    user,
    loading,
    hasRole,
    hasAnyRole,
    login,
    logout,
    refreshUser,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};
