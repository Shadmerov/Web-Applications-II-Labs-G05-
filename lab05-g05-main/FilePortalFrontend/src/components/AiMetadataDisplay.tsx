import React, { useEffect, useState } from 'react';
import axios from 'axios';
import './AiMetadataDisplay.css';

interface AiMetadata {
    summary: string | null;
    tags: string[];
    sensitivity: string | null;
    processingStatus: string;
    errorMessage?: string | null;
    createdAt?: string;
    updatedAt?: string;
}

interface AiMetadataDisplayProps {
    fileVersionId: string;
    fileId: string;
}

export const AiMetadataDisplay: React.FC<AiMetadataDisplayProps> = ({ fileVersionId, fileId }) => {
    const [metadata, setMetadata] = useState<AiMetadata | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string>('');

    useEffect(() => {
        fetchAiMetadata();
        // Poll every 5 seconds if processing
        const interval = setInterval(() => {
            if (metadata?.processingStatus === 'PROCESSING' || metadata?.processingStatus === 'PENDING') {
                fetchAiMetadata();
            }
        }, 5000);

        return () => clearInterval(interval);
    }, [fileVersionId]);

    const fetchAiMetadata = async () => {
        setLoading(true);
        try {
            const response = await axios.get<AiMetadata>(`/api/files/${fileVersionId}/ai-metadata`);
            setMetadata(response.data);
            setError('');
        } catch (err: any) {
            if (err.response?.status === 404) {
                // No metadata yet - might still be processing
                setMetadata({
                    summary: null,
                    tags: [],
                    sensitivity: null,
                    processingStatus: 'PENDING'
                });
                setError('');
            } else {
                console.error('Failed to fetch AI metadata:', err);
                const status = err.response?.status || 'Unknown';
                setError(`Failed to load AI metadata (Error ${status}). Click to retry.`);
            }
        } finally {
            setLoading(false);
        }
    };

    const handleRetry = () => {
        fetchAiMetadata();
    };

    const getSensitivityColor = (sensitivity: string | null): string => {
        switch (sensitivity?.toUpperCase()) {
            case 'PUBLIC':
                return '#4caf50';
            case 'INTERNAL':
                return '#2196f3';
            case 'CONFIDENTIAL':
                return '#ff9800';
            case 'HIGHLY_CONFIDENTIAL':
                return '#f44336';
            default:
                return '#757575';
        }
    };

    const getStatusIcon = (status: string): string => {
        switch (status?.toUpperCase()) {
            case 'COMPLETED':
                return '✓';
            case 'PROCESSING':
                return '⟳';
            case 'PENDING':
                return '⏳';
            case 'FAILED':
                return '✗';
            default:
                return '?';
        }
    };

    if (loading) {
        return (
            <div className="ai-metadata-container">
                <h3>🤖 AI Analysis</h3>
                <div className="ai-loading">
                    <div className="spinner"></div>
                    <p>Loading AI metadata...</p>
                </div>
            </div>
        );
    }

    if (error) {
        return (
            <div className="ai-metadata-container">
                <h3>🤖 AI Analysis</h3>
                <div className="ai-error">
                    <p>{error}</p>
                    <button onClick={handleRetry} className="retry-button" style={{marginTop: '10px', padding: '5px 10px', cursor: 'pointer'}}>
                        ↻ Retry
                    </button>
                </div>
            </div>
        );
    }

    if (!metadata) {
        return null;
    }

    return (
        <div className="ai-metadata-container">
            <div className="ai-header">
                <h3>🤖 AI Analysis</h3>
                <div className={`ai-status ai-status-${metadata.processingStatus?.toLowerCase()}`}>
                    <span className="status-icon">{getStatusIcon(metadata.processingStatus)}</span>
                    <span className="status-text">{metadata.processingStatus || 'UNKNOWN'}</span>
                </div>
            </div>

            {metadata.processingStatus === 'PENDING' && (
                <div className="ai-pending">
                    <div className="spinner"></div>
                    <p>AI analysis queued. Processing will begin shortly...</p>
                </div>
            )}

            {metadata.processingStatus === 'PROCESSING' && (
                <div className="ai-processing">
                    <div className="spinner"></div>
                    <p>AI is analyzing this document. This may take a moment...</p>
                </div>
            )}

            {metadata.processingStatus === 'FAILED' && (
                <div className="ai-failed">
                    <p><strong>⚠️ AI Analysis Failed</strong></p>
                    {metadata.errorMessage && (
                        <p className="error-message">Error: {metadata.errorMessage}</p>
                    )}
                    <button 
                        className="btn btn-sm retry-btn"
                        onClick={fetchAiMetadata}
                    >
                        Retry
                    </button>
                </div>
            )}

            {metadata.processingStatus === 'COMPLETED' && (
                <div className="ai-results">
                    {/* Sensitivity Badge */}
                    {metadata.sensitivity && (
                        <div className="ai-field sensitivity-field">
                            <label>Classification:</label>
                            <span 
                                className="sensitivity-badge"
                                style={{ backgroundColor: getSensitivityColor(metadata.sensitivity) }}
                            >
                                {metadata.sensitivity.replace(/_/g, ' ')}
                            </span>
                        </div>
                    )}

                    {/* Summary */}
                    {metadata.summary && (
                        <div className="ai-field summary-field">
                            <label>📝 Summary:</label>
                            <p className="summary-text">{metadata.summary}</p>
                        </div>
                    )}

                    {/* Tags */}
                    {metadata.tags && metadata.tags.length > 0 && (
                        <div className="ai-field tags-field">
                            <label>🏷️ Tags:</label>
                            <div className="tags-container">
                                {metadata.tags.map((tag, index) => (
                                    <span key={index} className="tag-badge">
                                        {tag}
                                    </span>
                                ))}
                            </div>
                        </div>
                    )}

                    {/* Timestamp */}
                    {metadata.updatedAt && (
                        <div className="ai-field timestamp-field">
                            <small className="timestamp">
                                Analyzed: {new Date(metadata.updatedAt).toLocaleString()}
                            </small>
                        </div>
                    )}
                </div>
            )}
        </div>
    );
};
