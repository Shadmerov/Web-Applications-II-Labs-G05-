import { useState, useEffect } from 'react';
import axios from 'axios';
import { useAuth } from '../context/AuthContext';
import { Link } from 'react-router-dom';

interface User {
  id: string;
  fullName: string;
  email: string;
  role: string;
  department?: string;
}

export const Users = () => {
  const { logout } = useAuth();
  const [users, setUsers] = useState<User[]>([]);
  const [loading, setLoading] = useState(true);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [editingUser, setEditingUser] = useState<User | null>(null);
  const [newUser, setNewUser] = useState({
    fullName: '',
    email: '',
    organization: 'Example Corp',
    role: 'STAFF',
    department: ''
  });
  const [editForm, setEditForm] = useState({
    department: '',
    role: ''
  });

  useEffect(() => {
    fetchUsers();
  }, []);

  const fetchUsers = async () => {
    try {
      const response = await axios.get('/api/users', { withCredentials: true });
      // Handle both array response and paginated response
      const usersData = Array.isArray(response.data) 
        ? response.data 
        : (response.data.content || response.data._embedded?.users || []);
      setUsers(usersData);
    } catch (err) {
      console.error('Failed to load users', err);
      setUsers([]);
    } finally {
      setLoading(false);
    }
  };

  const handleCreateUser = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const response = await axios.post('/api/users', newUser, { withCredentials: true });
      setUsers([...users, response.data]);
      setShowCreateModal(false);
      setNewUser({ fullName: '', email: '', organization: 'Example Corp', role: 'STAFF', department: '' });
    } catch (err) {
      console.error('Failed to create user', err);
      alert('Failed to create user');
    }
  };

  const handleEditClick = (user: User) => {
    setEditingUser(user);
    setEditForm({
      department: user.department || '',
      role: user.role
    });
  };

  const handleUpdateUser = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editingUser) return;

    try {
      const response = await axios.put(`/api/users/${editingUser.id}`, editForm, { withCredentials: true });
      setUsers(users.map(u => u.id === editingUser.id ? response.data : u));
      setEditingUser(null);
    } catch (err) {
      console.error('Failed to update user', err);
      alert('Failed to update user');
    }
  };

  const handleDelete = async (id: string) => {
    if (!window.confirm('Are you sure you want to delete this user?\n\nNote: This only removes the user from the local database. If the user still exists in Keycloak, they must be deleted there separately.')) return;
    try {
      await axios.delete(`/api/users/${id}`, { withCredentials: true });
      setUsers(users.filter(u => u.id !== id));
    } catch (err) {
      console.error('Failed to delete user', err);
      alert('Failed to delete user. You may not have permission.');
    }
  };

  const getRoleDisplay = (role: string) => {
    switch (role) {
      case 'MANAGER': return 'Manager';
      case 'STAFF': return 'Staff';
      case 'ADMIN': return 'Admin';
      default: return role;
    }
  };

  return (
    <div className="container">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <h1>👥 User Management</h1>
        <div>
            <Link to="/dashboard" className="btn" style={{ backgroundColor: '#757575', marginRight: '10px', display: 'inline-flex', alignItems: 'center' }}>Back to Dashboard</Link>
            <button onClick={logout} className="btn btn-danger" style={{ height: '45px', display: 'inline-flex', alignItems: 'center' }}>Logout</button>
        </div>
      </div>

      {loading ? (
        <p>Loading users...</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Full Name</th>
              <th>Email</th>
              <th>Department</th>
              <th>Role</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {users.map((u) => (
              <tr key={u.id}>
                <td>{u.id}</td>
                <td>{u.fullName}</td>
                <td>{u.email}</td>
                <td>{u.department || '-'}</td>
                <td>
                  <span className="role-badge">
                    {getRoleDisplay(u.role)}
                  </span>
                </td>
                <td>
                  <div style={{ display: 'flex', marginLeft: '-15px' }}>
                    <button 
                      className="btn"
                      style={{ padding: '5px 10px', fontSize: '0.8em', backgroundColor: '#2196F3', marginRight: '2px' }}
                      onClick={() => handleEditClick(u)}
                    >
                      Edit
                    </button>
                    <button 
                      className="btn btn-danger"
                      style={{ padding: '5px 10px', fontSize: '0.8em' }}
                      onClick={() => handleDelete(u.id)}
                    >
                      Delete
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}

      {showCreateModal && (
        <div style={{
          position: 'fixed', top: 0, left: 0, right: 0, bottom: 0,
          backgroundColor: 'rgba(0,0,0,0.5)', display: 'flex',
          justifyContent: 'center', alignItems: 'center', zIndex: 1000
        }}>
          <div style={{
            backgroundColor: 'white', padding: '20px', borderRadius: '8px',
            width: '400px', color: 'black'
          }}>
            <h3>Add New User</h3>
            <form onSubmit={handleCreateUser}>
              <div style={{ marginBottom: '15px' }}>
                <label style={{ display: 'block', marginBottom: '5px' }}>Full Name:</label>
                <input 
                  type="text" 
                  required
                  style={{ width: '100%', padding: '8px' }}
                  value={newUser.fullName}
                  onChange={e => setNewUser({...newUser, fullName: e.target.value})}
                />
              </div>
              <div style={{ marginBottom: '15px' }}>
                <label style={{ display: 'block', marginBottom: '5px' }}>Email:</label>
                <input 
                  type="email" 
                  required
                  style={{ width: '100%', padding: '8px' }}
                  value={newUser.email}
                  onChange={e => setNewUser({...newUser, email: e.target.value})}
                />
              </div>
              <div style={{ marginBottom: '15px' }}>
                <label style={{ display: 'block', marginBottom: '5px' }}>Department:</label>
                <input 
                  type="text" 
                  required
                  style={{ width: '100%', padding: '8px' }}
                  value={newUser.department}
                  onChange={e => setNewUser({...newUser, department: e.target.value})}
                  placeholder="e.g. IT, Sales, Finance"
                />
              </div>
              <div style={{ marginBottom: '15px' }}>
                <label style={{ display: 'block', marginBottom: '5px' }}>Role:</label>
                <select 
                  style={{ width: '100%', padding: '8px' }}
                  value={newUser.role}
                  onChange={e => setNewUser({...newUser, role: e.target.value})}
                >
                  <option value="STAFF">Staff</option>
                  <option value="MANAGER">Manager</option>
                  <option value="ADMIN">Admin</option>
                </select>
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px' }}>
                <button type="button" onClick={() => setShowCreateModal(false)} className="btn btn-danger">Cancel</button>
                <button type="submit" className="btn" style={{ backgroundColor: '#4CAF50' }}>Create</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {editingUser && (
        <div style={{
          position: 'fixed', top: 0, left: 0, right: 0, bottom: 0,
          backgroundColor: 'rgba(0,0,0,0.5)', display: 'flex',
          justifyContent: 'center', alignItems: 'center', zIndex: 1000
        }}>
          <div style={{
            backgroundColor: 'white', padding: '20px', borderRadius: '8px',
            width: '400px', color: 'black'
          }}>
            <h3>Edit User: {editingUser.fullName}</h3>
            <form onSubmit={handleUpdateUser}>
              <div style={{ marginBottom: '15px' }}>
                <label style={{ display: 'block', marginBottom: '5px' }}>Department:</label>
                <input 
                  type="text" 
                  style={{ width: '100%', padding: '8px' }}
                  value={editForm.department}
                  onChange={e => setEditForm({...editForm, department: e.target.value})}
                  placeholder="e.g. IT, Sales, Finance"
                />
              </div>
              {/* Role editing removed as per requirements */}
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px' }}>
                <button type="button" onClick={() => setEditingUser(null)} className="btn btn-danger">Cancel</button>
                <button type="submit" className="btn" style={{ backgroundColor: '#2196F3' }}>Update</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
