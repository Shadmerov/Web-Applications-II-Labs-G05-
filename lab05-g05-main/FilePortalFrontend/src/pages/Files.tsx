import React, { useEffect, useState } from 'react';
import axios from 'axios';
import { Link } from 'react-router-dom';
import FileUpload from '../components/FileUpload';
import { useAuth } from '../context/AuthContext';
import { ShareModal } from '../components/ShareModal';
import { AiMetadataDisplay } from '../components/AiMetadataDisplay';
import { RagSearchModal } from '../components/RagSearchModal';

interface FileMetadata {
    id: string;
    filename: string;
    contentType: string;
    size: number;
    createdAt: string;
    status: string;
    ownerId?: string;
    ownerName?: string;
}

interface FileShareDTO {
    id: string;
    fileId: string;
    sharedWithUserId: string;
    permission: string;
    createdAt: string;
    fileName?: string;
    contentType?: string;
    size?: number;
    ownerId?: string;
    ownerName?: string;
}

interface FileListResponse {
    content: FileMetadata[];
    totalPages: number;
    totalElements: number;
    size: number;
    number: number;
}

interface FileShareListResponse {
    content: FileShareDTO[];
    totalPages: number;
    totalElements: number;
    size: number;
    number: number;
}

export const Files: React.FC = () => {
    const { user, logout } = useAuth();
    const [activeTab, setActiveTab] = useState<'my-files' | 'shared-with-me' | 'department'>('my-files');
    
    const [myFiles, setMyFiles] = useState<FileMetadata[]>([]);
    const [sharedFiles, setSharedFiles] = useState<FileShareDTO[]>([]);
    const [departmentFiles, setDepartmentFiles] = useState<FileMetadata[]>([]);
    
    const [loading, setLoading] = useState<boolean>(true);
    const [error, setError] = useState<string>('');
    
    // Share Modal State
    const [isShareModalOpen, setIsShareModalOpen] = useState(false);
    const [fileToShare, setFileToShare] = useState<{id: string, filename: string} | null>(null);
    
    // AI Metadata Display State
    const [expandedFileId, setExpandedFileId] = useState<string | null>(null);
    
    // RAG Search Modal State
    const [isRagSearchOpen, setIsRagSearchOpen] = useState(false);

    const fetchMyFiles = async () => {
        try {
            setLoading(true);
            const response = await axios.get<FileListResponse>('/api/files');
            const content = response.data.content || (Array.isArray(response.data) ? response.data : []);
            setMyFiles(content as FileMetadata[]);
            setError('');
        } catch (err) {
            console.error('Failed to fetch my files:', err);
            setError('Failed to load files. Please try again.');
        } finally {
            setLoading(false);
        }
    };

    const fetchSharedFiles = async () => {
        if (!user?.userId) return;
        try {
            setLoading(true);
            const response = await axios.get<FileShareListResponse>(`/api/files/shared-with/${user.userId}`);
            const content = response.data.content || [];
            setSharedFiles(content);
            setError('');
        } catch (err) {
            console.error('Failed to fetch shared files:', err);
            setError('Failed to load shared files.');
        } finally {
            setLoading(false);
        }
    };

    const fetchDepartmentFiles = async () => {
        try {
            setLoading(true);
            const response = await axios.get<FileListResponse>('/api/files/department');
            const content = response.data.content || [];
            setDepartmentFiles(content as FileMetadata[]);
            setError('');
        } catch (err) {
            console.error('Failed to fetch department files:', err);
            setError('Failed to load department files.');
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        if (activeTab === 'my-files') {
            fetchMyFiles();
        } else if (activeTab === 'shared-with-me') {
            fetchSharedFiles();
        } else {
            fetchDepartmentFiles();
        }
    }, [activeTab, user]);

    const handleDownload = async (id: string, filename: string) => {
        try {
            const response = await axios.get(`/api/files/${id}/download`, {
                responseType: 'blob',
            });
            
            const url = window.URL.createObjectURL(new Blob([response.data]));
            const link = document.createElement('a');
            link.href = url;
            link.setAttribute('download', filename);
            document.body.appendChild(link);
            link.click();
            link.remove();
        } catch (err) {
            console.error('Download failed:', err);
            alert('Failed to download file');
        }
    };

    const handleDelete = async (id: string) => {
        if (!window.confirm('Are you sure you want to delete this file?')) return;
        
        try {
            await axios.delete(`/api/files/${id}`);
            fetchMyFiles(); 
        } catch (err) {
            console.error('Delete failed:', err);
            alert('Failed to delete file');
        }
    };

    const openShareModal = (file: FileMetadata) => {
        setFileToShare({ id: file.id, filename: file.filename });
        setIsShareModalOpen(true);
    };

    const toggleAiMetadata = (fileId: string) => {
        setExpandedFileId(expandedFileId === fileId ? null : fileId);
    };

    return (
        <div className="container">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <h1>File Management</h1>
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                    <button 
                        onClick={() => setIsRagSearchOpen(true)}
                        className="btn"
                        style={{ backgroundColor: '#9c27b0', color: 'white' }}
                    >
                        🔍 AI Search
                    </button>
                    <Link to="/dashboard" className="btn" style={{ backgroundColor: '#757575' }}>
                        Back to Dashboard
                    </Link>
                    <button onClick={logout} className="btn btn-danger">Logout</button>
                </div>
            </div>
            
            <div className="tabs" style={{ marginBottom: '20px', borderBottom: '1px solid #ccc' }}>
                <button 
                    className={`btn ${activeTab === 'my-files' ? 'btn-primary' : 'btn-secondary'}`}
                    style={{ marginRight: '10px', borderRadius: '5px 5px 0 0' }}
                    onClick={() => setActiveTab('my-files')}
                >
                    My Files
                </button>
                <button 
                    className={`btn ${activeTab === 'shared-with-me' ? 'btn-primary' : 'btn-secondary'}`}
                    style={{ borderRadius: '5px 5px 0 0' }}
                    onClick={() => setActiveTab('shared-with-me')}
                >
                    Shared with Me
                </button>
                <button 
                    className={`btn ${activeTab === 'department' ? 'btn-primary' : 'btn-secondary'}`}
                    style={{ borderRadius: '5px 5px 0 0', marginLeft: '10px' }}
                    onClick={() => setActiveTab('department')}
                >
                    Department Files
                </button>
            </div>

            {activeTab === 'my-files' && (
                <>
                    <FileUpload onUploadSuccess={fetchMyFiles} />
                    
                    <h2>My Files</h2>
                    {loading ? (
                        <p>Loading files...</p>
                    ) : error ? (
                        <p className="status-failed">{error}</p>
                    ) : myFiles.length === 0 ? (
                        <p>No files found.</p>
                    ) : (
                        <div className="file-list">
                            {myFiles.map(file => (
                                <div key={file.id} style={{ marginBottom: '20px' }}>
                                    <div className="file-item" style={{ display: 'flex', justifyContent: 'space-between', padding: '10px', borderBottom: '1px solid #eee' }}>
                                        <div style={{ flex: 1 }}>
                                            <strong>{file.filename}</strong>
                                            <br />
                                            <small>{file.contentType} - {(file.size / 1024).toFixed(2)} KB</small>
                                            <br />
                                            <small>Created: {new Date(file.createdAt).toLocaleString()}</small>
                                        </div>
                                        <div style={{ display: 'flex', gap: '5px', alignItems: 'flex-start' }}>
                                            <button 
                                                onClick={() => toggleAiMetadata(file.id)}
                                                className="btn btn-sm"
                                                style={{ backgroundColor: '#9c27b0', color: 'white' }}
                                            >
                                                {expandedFileId === file.id ? '🔽 Hide AI' : '🤖 View AI'}
                                            </button>
                                            <button 
                                                onClick={() => handleDownload(file.id, file.filename)}
                                                className="btn btn-sm"
                                                style={{ backgroundColor: '#4caf50', color: 'white' }}
                                            >
                                                Download
                                            </button>
                                            <button 
                                                onClick={() => openShareModal(file)}
                                                className="btn btn-sm"
                                                style={{ backgroundColor: '#2196f3', color: 'white' }}
                                            >
                                                Share
                                            </button>
                                            <button 
                                                onClick={() => handleDelete(file.id)}
                                                className="btn btn-sm btn-danger"
                                            >
                                                Delete
                                            </button>
                                        </div>
                                    </div>
                                    
                                    {/* AI Metadata Display */}
                                    {expandedFileId === file.id && (
                                        <AiMetadataDisplay 
                                            fileVersionId={file.id} 
                                            fileId={file.id}
                                        />
                                    )}
                                </div>
                            ))}
                        </div>
                    )}
                </>
            )}

            {activeTab === 'shared-with-me' && (
                <>
                    <h2>Shared with Me</h2>
                    {loading ? (
                        <p>Loading shared files...</p>
                    ) : error ? (
                        <p className="status-failed">{error}</p>
                    ) : sharedFiles.length === 0 ? (
                        <p>No shared files found.</p>
                    ) : (
                        <div className="file-list">
                            {sharedFiles.map(share => (
                                <div key={share.id} className="file-item" style={{ display: 'flex', justifyContent: 'space-between', padding: '10px', borderBottom: '1px solid #eee' }}>
                                    <div>
                                        <strong>{share.fileName || 'Unknown File'}</strong>
                                        <br />
                                        <small>{share.contentType} - {share.size ? (share.size / 1024).toFixed(2) : 0} KB</small>
                                        <br />
                                        {share.ownerName && <><small>File owner: {share.ownerName}</small><br /></>}
                                        <small>Shared on: {new Date(share.createdAt).toLocaleString()}</small>
                                    </div>
                                    <div>
                                        <button 
                                            onClick={() => handleDownload(share.fileId, share.fileName || 'download')}
                                            className="btn btn-sm"
                                            style={{ backgroundColor: '#4caf50', color: 'white' }}
                                        >
                                            Download
                                        </button>
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                </>
            )}

            {activeTab === 'department' && (
                <>
                    <h2>Department Files</h2>
                    {loading ? (
                        <p>Loading department files...</p>
                    ) : error ? (
                        <p className="status-failed">{error}</p>
                    ) : departmentFiles.length === 0 ? (
                        <p>No department files found.</p>
                    ) : (
                        <div className="file-list">
                            {departmentFiles.map(file => (
                                <div key={file.id} className="file-item" style={{ display: 'flex', justifyContent: 'space-between', padding: '10px', borderBottom: '1px solid #eee' }}>
                                    <div>
                                        <strong>{file.filename}</strong>
                                        <br />
                                        <small>{file.contentType} - {(file.size / 1024).toFixed(2)} KB</small>
                                        <br />
                                        {file.ownerName && <><small>File owner: {file.ownerName}</small><br /></>}
                                        <small>Created: {new Date(file.createdAt).toLocaleString()}</small>
                                    </div>
                                    <div style={{ display: 'flex', gap: '5px' }}>
                                        <button 
                                            onClick={() => handleDownload(file.id, file.filename)}
                                            className="btn btn-sm"
                                            style={{ backgroundColor: '#4caf50', color: 'white' }}
                                        >
                                            Download
                                        </button>
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                </>
            )}

            {/* Share Modal */}
            {fileToShare && (
                <ShareModal 
                    isOpen={isShareModalOpen}
                    onClose={() => setIsShareModalOpen(false)}
                    fileId={fileToShare.id}
                    filename={fileToShare.filename}
                    onSuccess={() => {
                        alert('File shared successfully!');
                    }}
                    currentUserId={user?.userId || ''}
                />
            )}

            {/* RAG Search Modal */}
            <RagSearchModal 
                isOpen={isRagSearchOpen}
                onClose={() => setIsRagSearchOpen(false)}
            />
        </div>
    );
};
