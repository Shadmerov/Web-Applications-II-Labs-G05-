import { Link } from 'react-router-dom';

export const Unauthorized = () => (
  <div className="container" style={{ textAlign: 'center', marginTop: '100px' }}>
    <h1 style={{ fontSize: '4em', color: '#f44336' }}>403</h1>
    <h2>Access Denied</h2>
    <p>You do not have permission to view this page.</p>
    <div style={{ marginTop: '20px' }}>
        <Link to="/dashboard" className="btn">
            Go to Dashboard
        </Link>
    </div>
  </div>
);
