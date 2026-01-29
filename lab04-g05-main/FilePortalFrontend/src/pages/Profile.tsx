import { useState, useEffect } from 'react';
import axios from 'axios';
import { useAuth } from '../context/AuthContext';
import { Link } from 'react-router-dom';

interface UserInfo {
  userId: string;
  username: string;
  name: string;
  email: string;
  roles: string[];
}

interface UserProfile {
  id: string;
  fullName: string;
  email: string;
  organization: string;
  role: string;
  department?: string;
  storageQuota?: number;
  notes?: string;
  createdAt: string;
}

export const Profile = () => {
  const { logout } = useAuth();
  const [userInfo, setUserInfo] = useState<UserInfo | null>(null);
  const [userProfile, setUserProfile] = useState<UserProfile | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchUserInfo();
  }, []);

  const fetchUserInfo = async () => {
    try {
      // 1. Get Auth Info (from Gateway/Keycloak)
      const authResponse = await axios.get('/api/auth/userinfo', { withCredentials: true });
      if (authResponse.data.authenticated) {
        setUserInfo(authResponse.data);
        
        // 2. Get Business Profile (from UserDetailService)
        try {
          const profileResponse = await axios.get<UserProfile>('/api/users/me');
          setUserProfile(profileResponse.data);
        } catch (profileErr) {
          console.error('Failed to load business profile', profileErr);
          // Don't fail completely if business profile is missing (e.g. first login before sync)
        }
      }
    } catch (err) {
      console.error('Failed to load user info', err);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="container">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <h1>👤 User Details</h1>
        <div style={{ display: 'flex', alignItems: 'center' }}>
                            <Link to="/dashboard" className="btn" style={{ backgroundColor: '#757575', marginRight: '10px', display: 'inline-flex', alignItems: 'center' }}>Back to Dashboard</Link>
                            <button onClick={logout} className="btn btn-danger" style={{ height: '45px', display: 'inline-flex', alignItems: 'center' }}>Logout</button>
        </div>
      </div>

      {loading ? (
        <p>Loading profile...</p>
      ) : userInfo ? (
        <div className="card">
          <div style={{ padding: '20px' }}>
            <div className="form-group">
              <label>Full Name</label>
              <div className="value-display">{userProfile?.fullName || userInfo.name}</div>
            </div>
            
            <div className="form-group">
              <label>Username</label>
              <div className="value-display">{userInfo.username}</div>
            </div>

            <div className="form-group">
              <label>Email</label>
              <div className="value-display">{userInfo.email}</div>
            </div>

            <div className="form-group">
              <label>User ID</label>
              <div className="value-display">{userInfo.userId}</div>
            </div>

            {userProfile?.department && (
              <div className="form-group">
                <label>Department</label>
                <div className="value-display">
                  {userProfile.department}
                </div>
              </div>
            )}

            {/* Organization hidden as per requirements */}

            <div className="form-group">
              <label>Roles</label>
              <div style={{ display: 'flex', gap: '5px', marginTop: '5px' }}>
                {userInfo.roles.map(role => (
                  <span key={role} className="role-badge">
                    {role}
                  </span>
                ))}
              </div>
            </div>
          </div>
        </div>
      ) : (
        <p>Failed to load profile information.</p>
      )}
    </div>
  );
};
