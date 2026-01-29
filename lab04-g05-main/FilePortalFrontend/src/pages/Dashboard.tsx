import { useAuth } from '../context/AuthContext';
import { Link } from 'react-router-dom';

export const Dashboard = () => {
  const { user, logout } = useAuth();

  return (
    <div className="container">
      <h1>🔐 File Management System</h1>
      <p>Welcome to the File Portal</p>

      <div className="auth-info">
        <p><strong>Status:</strong> Authenticated ✓</p>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div>
                <p><strong>User:</strong> {user?.name || user?.username}</p>
                <p><strong>Roles:</strong> {user?.roles?.map(role => <span key={role} className="role-badge">{role}</span>)}</p>
            </div>
            <button onClick={logout} className="btn btn-danger">Logout</button>
        </div>
      </div>

      <div style={{ marginTop: '30px' }}>
        <h3>Available Services:</h3>
        
        <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
            <Link to="/profile" className="btn" style={{ backgroundColor: '#2196f3' }}>
                👤 User Details
            </Link>

            <Link to="/files" className="btn" style={{ backgroundColor: '#2196f3' }}>
                📁 Manage Files (Upload & List)
            </Link>

            {user?.roles?.includes('admin') && (
              <Link to="/users" className="btn" style={{ backgroundColor: '#2196f3' }}>
                  👥 User Management
              </Link>
            )}
        </div>
      </div>
    </div>
  );
};
