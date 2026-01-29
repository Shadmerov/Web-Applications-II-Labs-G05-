import React, { useState } from 'react';
import axios from 'axios';
import './RagSearchModal.css';

interface SearchResult {
    fileId: string;
    fileName: string;
    relevanceScore: number;
    excerpt: string;
    sensitivity?: string;
}

interface RagSearchModalProps {
    isOpen: boolean;
    onClose: () => void;
}

export const RagSearchModal: React.FC<RagSearchModalProps> = ({ isOpen, onClose }) => {
    const [query, setQuery] = useState('');
    const [results, setResults] = useState<SearchResult[]>([]);
    const [answer, setAnswer] = useState<string>('');
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');
    const [searchMode, setSearchMode] = useState<'query' | 'search'>('query');

    const handleSearch = async () => {
        if (!query.trim()) {
            setError('Please enter a search query');
            return;
        }

        setLoading(true);
        setError('');
        setResults([]);
        setAnswer('');

        try {
            if (searchMode === 'query') {
                // RAG Query - Get AI-generated answer
                const response = await axios.post('/api/ai/query', {
                    query: query,
                    topK: 5
                });
                setAnswer(response.data.answer);
                setResults(response.data.sources || []);
            } else {
                // Semantic Search - Get relevant documents
                const response = await axios.post('/api/ai/search', {
                    query: query,
                    topK: 10
                });
                setResults(response.data.results || []);
            }
        } catch (err: any) {
            console.error('Search failed:', err);
            setError(err.response?.data?.message || 'Failed to perform search. Please try again.');
        } finally {
            setLoading(false);
        }
    };

    const handleKeyPress = (e: React.KeyboardEvent) => {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            handleSearch();
        }
    };

    const getSensitivityColor = (sensitivity?: string): string => {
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

    if (!isOpen) return null;

    return (
        <div className="rag-modal-overlay" onClick={onClose}>
            <div className="rag-modal-content" onClick={(e) => e.stopPropagation()}>
                <div className="rag-modal-header">
                    <h2>🔍 AI-Powered Document Search</h2>
                    <button className="close-btn" onClick={onClose}>×</button>
                </div>

                <div className="search-mode-tabs">
                    <button 
                        className={`mode-tab ${searchMode === 'query' ? 'active' : ''}`}
                        onClick={() => setSearchMode('query')}
                    >
                        💬 Ask Question
                    </button>
                    <button 
                        className={`mode-tab ${searchMode === 'search' ? 'active' : ''}`}
                        onClick={() => setSearchMode('search')}
                    >
                        📄 Find Documents
                    </button>
                </div>

                <div className="search-container">
                    <textarea
                        className="search-input"
                        placeholder={
                            searchMode === 'query' 
                                ? "Ask a question about your documents (e.g., 'What are the Q4 revenue projections?')" 
                                : "Search for documents (e.g., 'financial reports 2024')"
                        }
                        value={query}
                        onChange={(e) => setQuery(e.target.value)}
                        onKeyPress={handleKeyPress}
                        rows={3}
                    />
                    <button 
                        className="search-btn"
                        onClick={handleSearch}
                        disabled={loading}
                    >
                        {loading ? (
                            <>
                                <div className="spinner-small"></div>
                                Searching...
                            </>
                        ) : (
                            <>🔍 Search</>
                        )}
                    </button>
                </div>

                {error && (
                    <div className="search-error">
                        <p>⚠️ {error}</p>
                    </div>
                )}

                {searchMode === 'query' && answer && (
                    <div className="answer-section">
                        <h3>💡 Answer:</h3>
                        <div className="answer-text">
                            {answer}
                        </div>
                    </div>
                )}

                {results.length > 0 && (
                    <div className="results-section">
                        <h3>
                            {searchMode === 'query' ? '📚 Sources:' : '📄 Relevant Documents:'}
                        </h3>
                        <div className="results-list">
                            {results.map((result, index) => (
                                <div key={index} className="result-item">
                                    <div className="result-header">
                                        <span className="result-filename">{result.fileName}</span>
                                        {result.sensitivity && (
                                            <span 
                                                className="result-sensitivity"
                                                style={{ backgroundColor: getSensitivityColor(result.sensitivity) }}
                                            >
                                                {result.sensitivity.replace(/_/g, ' ')}
                                            </span>
                                        )}
                                    </div>
                                    <div className="result-excerpt">
                                        {result.excerpt}
                                    </div>
                                    <div className="result-footer">
                                        <span className="result-score">
                                            Relevance: {(result.relevanceScore * 100).toFixed(1)}%
                                        </span>
                                    </div>
                                </div>
                            ))}
                        </div>
                    </div>
                )}

                {!loading && !error && !answer && results.length === 0 && query && (
                    <div className="no-results">
                        <p>No results found. Try a different query.</p>
                    </div>
                )}
            </div>
        </div>
    );
};
