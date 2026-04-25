import { useState, useEffect, useCallback } from 'react';
import { useDropzone } from 'react-dropzone';
import { documentAPI } from '../api';
import {
  HiOutlineCloudArrowUp,
  HiOutlineDocumentText,
  HiOutlineEye,
  HiOutlineXMark,
} from 'react-icons/hi2';

const statusBadge = (status) => {
  const map = {
    DONE: 'badge-success',
    PROCESSING: 'badge-warning',
    PENDING: 'badge-pending',
    FAILED: 'badge-error',
  };
  return map[status] || 'badge-info';
};

const formatSize = (bytes) => {
  if (bytes < 1024) return bytes + ' B';
  if (bytes < 1048576) return (bytes / 1024).toFixed(1) + ' KB';
  return (bytes / 1048576).toFixed(1) + ' MB';
};

export default function DocumentLibrary() {
  const [documents, setDocuments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [ticker, setTicker] = useState('');
  const [selectedDoc, setSelectedDoc] = useState(null);
  const [chunks, setChunks] = useState([]);
  const [showChunks, setShowChunks] = useState(false);
  const [uploadError, setUploadError] = useState('');

  const fetchDocuments = async () => {
    try {
      const { data } = await documentAPI.list();
      setDocuments(data);
    } catch (err) {
      console.error('Failed to fetch documents:', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchDocuments();
    const interval = setInterval(fetchDocuments, 5000); // poll for status
    return () => clearInterval(interval);
  }, []);

  const onDrop = useCallback(
    async (acceptedFiles) => {
      if (acceptedFiles.length === 0) return;
      setUploading(true);
      setUploadError('');
      try {
        for (const file of acceptedFiles) {
          await documentAPI.upload(file, ticker || null);
        }
        setTicker('');
        await fetchDocuments();
      } catch (err) {
        console.error('Upload failed:', err);
        setUploadError(err.response?.data?.message || err.message || 'Upload failed');
      } finally {
        setUploading(false);
      }
    },
    [ticker]
  );

  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    onDrop,
    accept: {
      'application/pdf': ['.pdf'],
      'application/vnd.openxmlformats-officedocument.wordprocessingml.document': ['.docx'],
      'text/plain': ['.txt'],
    },
    maxSize: 52428800, // 50MB
  });

  const viewChunks = async (doc) => {
    setSelectedDoc(doc);
    setShowChunks(true);
    try {
      const { data } = await documentAPI.getChunks(doc.id);
      setChunks(data);
    } catch (err) {
      console.error('Failed to load chunks:', err);
    }
  };

  return (
    <div className="p-8">
      <div className="flex items-center justify-between mb-8">
        <div>
          <h1 className="text-2xl font-bold text-gray-100">Document Library</h1>
          <p className="text-gray-500 mt-1">
            Upload and manage financial documents for analysis
          </p>
        </div>
        <div className="flex items-center gap-3">
          <input
            type="text"
            placeholder="Ticker (e.g. AAPL)"
            value={ticker}
            onChange={(e) => setTicker(e.target.value.toUpperCase())}
            className="input-field w-40"
          />
        </div>
      </div>

      {/* Upload Zone */}
      {uploadError && (
        <div className="mb-4 p-3 bg-red-900/30 border-red-700 rounded-lg test-red-300 text-sm">
          Upload failed: {uploadError}
        </div>
      )
      }
      <div
        {...getRootProps()}
        className={`border-2 border-dashed rounded-xl p-12 text-center cursor-pointer transition-all mb-8 ${
          isDragActive
            ? 'border-primary-400 bg-primary-600/10'
            : 'border-dark-600 hover:border-dark-400 bg-dark-900/50'
        }`}
      >
        <input {...getInputProps()} />
        <HiOutlineCloudArrowUp
          className={`w-12 h-12 mx-auto mb-4 ${
            isDragActive ? 'text-primary-400' : 'text-gray-500'
          }`}
        />
        {uploading ? (
          <p className="text-primary-400 font-medium">Uploading...</p>
        ) : isDragActive ? (
          <p className="text-primary-400 font-medium">Drop files here</p>
        ) : (
          <>
            <p className="text-gray-300 font-medium">
              Drag & drop financial documents here
            </p>
            <p className="text-gray-500 text-sm mt-2">
              PDF, DOCX, TXT — up to 50MB
            </p>
          </>
        )}
      </div>

      {/* Document Grid */}
      {loading ? (
        <div className="flex justify-center py-12">
          <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary-400" />
        </div>
      ) : documents.length === 0 ? (
        <div className="text-center py-16 text-gray-500">
          <HiOutlineDocumentText className="w-16 h-16 mx-auto mb-4 opacity-50" />
          <p className="text-lg">No documents uploaded yet</p>
          <p className="text-sm mt-1">Upload your first document to get started</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {documents.map((doc) => (
            <div key={doc.id} className="card hover:border-dark-500 transition-colors">
              <div className="flex items-start justify-between mb-3">
                <div className="flex items-center gap-3">
                  <div className="p-2 bg-primary-600/20 rounded-lg">
                    <HiOutlineDocumentText className="w-5 h-5 text-primary-400" />
                  </div>
                  <div className="min-w-0">
                    <p className="text-sm font-medium text-gray-200 truncate">
                      {doc.originalFilename}
                    </p>
                    <p className="text-xs text-gray-500">{formatSize(doc.fileSize)}</p>
                  </div>
                </div>
                <span className={statusBadge(doc.ingestionStatus)}>
                  {doc.ingestionStatus}
                </span>
              </div>

              <div className="flex items-center gap-4 text-xs text-gray-500 mb-4">
                {doc.ticker && (
                  <span className="bg-dark-700 px-2 py-0.5 rounded text-gray-300">
                    {doc.ticker}
                  </span>
                )}
                <span>{new Date(doc.uploadedAt).toLocaleDateString()}</span>
                {doc.chunksCreated > 0 && <span>{doc.chunksCreated} chunks</span>}
              </div>

              <button
                onClick={() => viewChunks(doc)}
                className="flex items-center gap-2 text-sm text-primary-400 hover:text-primary-300 transition-colors"
              >
                <HiOutlineEye className="w-4 h-4" />
                View Chunks
              </button>
            </div>
          ))}
        </div>
      )}

      {/* Chunks Modal */}
      {showChunks && (
        <div className="fixed inset-0 bg-black/60 backdrop-blur-sm flex items-center justify-center z-50 p-4">
          <div className="bg-dark-800 border border-dark-700 rounded-xl w-full max-w-3xl max-h-[80vh] flex flex-col">
            <div className="flex items-center justify-between p-6 border-b border-dark-700">
              <div>
                <h3 className="text-lg font-semibold text-gray-100">
                  {selectedDoc?.originalFilename}
                </h3>
                <p className="text-sm text-gray-500">{chunks.length} chunks</p>
              </div>
              <button
                onClick={() => setShowChunks(false)}
                className="p-2 text-gray-400 hover:text-gray-200 rounded-lg hover:bg-dark-700"
              >
                <HiOutlineXMark className="w-5 h-5" />
              </button>
            </div>
            <div className="flex-1 overflow-auto p-6 space-y-4">
              {chunks.map((chunk, idx) => (
                <div
                  key={chunk.id || idx}
                  className="bg-dark-900 border border-dark-700 rounded-lg p-4"
                >
                  <div className="flex items-center gap-3 mb-2 text-xs text-gray-500">
                    <span>Chunk #{chunk.chunkIndex}</span>
                    {chunk.pageNumber && <span>Page {chunk.pageNumber}</span>}
                    {chunk.section && <span>§ {chunk.section}</span>}
                    {chunk.tokenCount && <span>{chunk.tokenCount} tokens</span>}
                  </div>
                  <p className="text-sm text-gray-300 whitespace-pre-wrap line-clamp-6">
                    {chunk.content}
                  </p>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
