import React, { useState, useEffect } from 'react';
import axios from 'axios';

interface User {
    id: string;
    fullName: string;
    email: string;
    role: string;
}

interface ShareModalProps {
    isOpen: boolean;
    onClose: () => void;
    fileId: string;
    filename: string;
    onSuccess: () => void;
    currentUserId: string;
}

export const ShareModal: React.FC<ShareModalProps> = ({ isOpen, onClose, fileId, filename, onSuccess, currentUserId }) => {
    const [users, setUsers] = useState<User[]>([]);
    const [selectedUserId, setSelectedUserId] = useState<string>('');
    // Permission functionality removed - defaulting to READ internally if needed
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');
    const [sharing, setSharing] = useState(false);

    useEffect(() => {
        if (isOpen) {
            fetchUsers();
            setSelectedUserId('');
            setError('');
        }
    }, [isOpen]);

    const fetchUsers = async () => {
        try {
            setLoading(true);
            // Fetch users for the dropdown
            const response = await axios.get('/api/users');
            const content = response.data.content || (Array.isArray(response.data) ? response.data : []);
            // Filter out current user
            const filteredUsers = content.filter((u: User) => u.id !== currentUserId);
            setUsers(filteredUsers);
        } catch (err) {
            console.error('Failed to fetch users:', err);
            setError('Failed to load users list');
        } finally {
            setLoading(false);
        }
    };

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!selectedUserId) {
            setError('Please select a user');
            return;
        }

        try {
            setSharing(true);
            await axios.post(`/api/files/${fileId}/shares`, {
                userId: selectedUserId,
                permission: 'READ' // Defaulting to READ as permission selection is removed
            });
            onSuccess();
            onClose();
        } catch (err) {
            console.error('Failed to share file:', err);
            setError('Failed to share file. Please try again.');
        } finally {
            setSharing(false);
        }
    };

    if (!isOpen) return null;

    return (
        <div className="modal-overlay">
            <div className="modal-content">
                <h2>Share File</h2>
                <p>Sharing <strong>{filename}</strong></p>
                
                {error && <div className="error-message">{error}</div>}
                
                <form onSubmit={handleSubmit}>
                    <div className="form-group">
                        <label>Share with User:</label>
                        {loading ? (
                            <p>Loading users...</p>
                        ) : (
                            <select 
                                value={selectedUserId} 
                                onChange={(e) => setSelectedUserId(e.target.value)}
                                className="form-control"
                                required
                            >
                                <option value="">-- Select a user --</option>
                                {users.map(user => (
                                    <option key={user.id} value={user.id}>
                                        {user.fullName} ({user.email}) - {user.role === 'MANAGER' ? 'Manager' : user.role === 'STAFF' ? 'Staff' : user.role}
                                    </option>
                                ))}
                            </select>
                        )}
                    </div>
                    
                    <div className="modal-actions">
                        <button type="button" onClick={onClose} className="btn btn-secondary">Cancel</button>
                        <button type="submit" disabled={sharing || loading} className="btn btn-primary">
                            {sharing ? 'Sharing...' : 'Share'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
};
