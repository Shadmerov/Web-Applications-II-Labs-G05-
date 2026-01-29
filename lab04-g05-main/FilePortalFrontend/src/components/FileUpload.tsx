import React, { useState, type ChangeEvent } from 'react';
import { Upload } from 'tus-js-client';
import axios from 'axios';

const FileUpload: React.FC<{ onUploadSuccess?: () => void }> = ({ onUploadSuccess }) => {
    const [file, setFile] = useState<File | null>(null);
    const [progress, setProgress] = useState<number>(0);
    const [uploading, setUploading] = useState<boolean>(false);
    const [message, setMessage] = useState<string>('');
    const [uploadId, setUploadId] = useState<string | null>(null);

    const handleFileChange = (e: ChangeEvent<HTMLInputElement>) => {
        if (e.target.files && e.target.files.length > 0) {
            setFile(e.target.files[0]);
            setMessage('');
            setProgress(0);
        }
    };

    const handleUpload = () => {
        if (!file) {
            setMessage('Please select a file first');
            return;
        }

        setUploading(true);
        setMessage('');

        // Create a new tus upload
        const upload = new Upload(file, {
            endpoint: '/api/uploads/', // Gateway proxy endpoint
            retryDelays: [0, 1000, 3000],
            metadata: {
                filename: file.name,
                filetype: file.type
            },
            // Override uploaded URL to use relative path through proxy
            uploadUrl: undefined,
            // Disable fingerprint storage to prevent URL caching
            removeFingerprintOnSuccess: true,
            storeFingerprintForResuming: false,
            onError: async (error) => {
                console.error('Upload failed:', error);
                setMessage('Upload failed: ' + error.message);
                setUploading(false);
                
                // Auto-delete failed upload
                if (uploadId) {
                    try {
                        await axios.delete(`/api/uploads/${uploadId}`, { withCredentials: true });
                        console.log('Cleaned up failed upload');
                    } catch (e) {
                        console.error('Failed to clean up failed upload:', e);
                    }
                }
            },
            onProgress: (bytesUploaded, bytesTotal) => {
                const percentage = (bytesUploaded / bytesTotal) * 100;
                setProgress(percentage);
            },
            onSuccess: () => {
                console.log('Upload finished:', upload.url);
                setMessage('Upload successful!');
                setUploading(false);
                setFile(null);
                setUploadId(null);
                if (onUploadSuccess) {
                    onUploadSuccess();
                }
            },
            onAfterResponse: (req, res) => {
                // Rewrite Location header to use proxy path
                const location = res.getHeader('Location');
                if (location) {
                    // Extract upload ID from absolute URL
                    const match = location.match(/\/uploads\/([^\/]+)$/);
                    if (match) {
                        const id = match[1];
                        setUploadId(id);
                        // Force TUS to use the proxy path
                        (upload as any).url = `/api/uploads/${id}`;
                    }
                }
            },
        });

        // Start the upload
        upload.start();
    };

    return (
        <div className="user-details" style={{ marginTop: '20px' }}>
            <h3>Upload File (TUS)</h3>
            <div className="form-group">
                <input type="file" onChange={handleFileChange} disabled={uploading} />
            </div>
            {file && (
                <button className="btn" onClick={handleUpload} disabled={uploading}>
                    {uploading ? 'Uploading...' : 'Start Upload'}
                </button>
            )}
            
            {uploading && (
                <div className="progress-bar">
                    <div 
                        className="progress-fill" 
                        style={{ width: `${progress}%` }}
                    ></div>
                </div>
            )}
            
            {message && <p style={{ marginTop: '10px', fontWeight: 'bold' }}>{message}</p>}
        </div>
    );
};

export default FileUpload;
