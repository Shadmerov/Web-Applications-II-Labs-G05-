import { useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { useNavigate } from 'react-router-dom';

export const Login = () => {
  const { user, login } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    if (user?.authenticated) {
      navigate('/dashboard');
    }
  }, [user, navigate]);

  return (
    <div className="container" style={{ textAlign: 'center', marginTop: '100px', maxWidth: '400px' }}>
      <h1>🔐 File Portal</h1>
      <p>Secure file storage and collaboration</p>
      
      <div style={{ marginTop: '30px' }}>
        <button
          onClick={login}
          className="btn"
          style={{ width: '100%', padding: '15px', fontSize: '1.1em' }}
        >
          Sign In with Keycloak
        </button>
      </div>
      
      <p style={{ marginTop: '20px', fontSize: '0.9em', color: '#666' }}>
        OAuth2 / OIDC Authentication
      </p>
    </div>
  );
};
