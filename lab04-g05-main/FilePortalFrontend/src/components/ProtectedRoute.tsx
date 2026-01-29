import { Navigate } from 'react-router-dom';
import type { ReactNode } from 'react';
import { useAuth } from '../context/AuthContext';

interface ProtectedRouteProps {
  children: ReactNode;
  requiredRole?: string;
  requiredAnyRole?: string[];
}

export const ProtectedRoute = ({ children, requiredRole, requiredAnyRole }: ProtectedRouteProps) => {
  const { user, loading, hasRole, hasAnyRole } = useAuth();

  if (loading) {
    return (
      <div className="flex items-center justify-center min-h-screen">
        <div className="text-xl">Loading...</div>
      </div>
    );
  }

  if (!user?.authenticated) {
    return <Navigate to="/login" replace />;
  }

  if (requiredRole && !hasRole(requiredRole)) {
    return <Navigate to="/unauthorized" replace />;
  }

  if (requiredAnyRole && !hasAnyRole(...requiredAnyRole)) {
    return <Navigate to="/unauthorized" replace />;
  }

  return <>{children}</>;
};
