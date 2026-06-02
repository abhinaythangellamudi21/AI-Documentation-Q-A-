import React, { useEffect, useState, useCallback } from 'react'
import { useNavigate } from 'react-router-dom'
import { useDropzone } from 'react-dropzone'
import { FileText, Upload, Trash2, MessageSquare, LogOut, RefreshCw } from 'lucide-react'
import { getDocuments, uploadDocument, deleteDocument, Document } from '../api/documents'
import { useAuth } from '../context/AuthContext'

export default function DashboardPage() {
  const [documents, setDocuments] = useState<Document[]>([])
  const [uploading, setUploading] = useState(false)
  const [uploadProgress, setUploadProgress] = useState(0)
  const [loading, setLoading] = useState(true)
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const fetchDocuments = async () => {
    try {
      const { data } = await getDocuments()
      setDocuments(data)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { fetchDocuments() }, [])

  const onDrop = useCallback(async (files: File[]) => {
    const file = files[0]
    if (!file) return
    setUploading(true)
    setUploadProgress(0)
    try {
      await uploadDocument(file, setUploadProgress)
      await fetchDocuments()
    } finally {
      setUploading(false)
      setUploadProgress(0)
    }
  }, [])

  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    onDrop, accept: { 'application/pdf': ['.pdf'] }, maxFiles: 1
  })

  const handleDelete = async (id: number) => {
    if (!confirm('Delete this document?')) return
    await deleteDocument(id)
    setDocuments(docs => docs.filter(d => d.id !== id))
  }

  const statusColor = (status: Document['status']) => {
    const map = { PENDING: 'text-yellow-400', PROCESSING: 'text-blue-400', READY: 'text-green-400', FAILED: 'text-red-400' }
    return map[status]
  }

  const formatSize = (bytes: number) => bytes < 1024 * 1024
    ? `${(bytes / 1024).toFixed(1)} KB`
    : `${(bytes / (1024 * 1024)).toFixed(1)} MB`

  return (
    <div className="min-h-screen bg-gray-950 text-white">
      <nav className="border-b border-gray-800 px-6 py-4 flex items-center justify-between">
        <div className="flex items-center gap-2 text-xl font-bold">
          <FileText className="text-violet-400" size={24} />
          DocMind AI
        </div>
        <div className="flex items-center gap-4">
          <span className="text-gray-400 text-sm">{user?.name}</span>
          <span className="text-xs bg-violet-900 text-violet-300 px-2 py-1 rounded-full">{user?.plan}</span>
          <button onClick={logout} className="text-gray-400 hover:text-white transition">
            <LogOut size={18} />
          </button>
        </div>
      </nav>

      <main className="max-w-4xl mx-auto px-6 py-10">
        <div
          {...getRootProps()}
          className={`border-2 border-dashed rounded-2xl p-12 text-center cursor-pointer transition mb-10
            ${isDragActive ? 'border-violet-400 bg-violet-500/10' : 'border-gray-700 hover:border-gray-600'}`}
        >
          <input {...getInputProps()} />
          {uploading ? (
            <div>
              <div className="w-48 mx-auto bg-gray-800 rounded-full h-2 mb-3">
                <div className="bg-violet-500 h-2 rounded-full transition-all" style={{ width: `${uploadProgress}%` }} />
              </div>
              <p className="text-gray-400">Uploading... {uploadProgress}%</p>
            </div>
          ) : (
            <div>
              <Upload className="mx-auto mb-4 text-gray-500" size={40} />
              <p className="text-white font-medium mb-1">Drop a PDF here or click to browse</p>
              <p className="text-gray-500 text-sm">Max file size: 50MB</p>
            </div>
          )}
        </div>

        <div className="flex items-center justify-between mb-6">
          <h2 className="text-xl font-semibold">Your Documents ({documents.length})</h2>
          <button onClick={fetchDocuments} className="text-gray-400 hover:text-white">
            <RefreshCw size={18} />
          </button>
        </div>

        {loading ? (
          <p className="text-gray-500 text-center py-10">Loading...</p>
        ) : documents.length === 0 ? (
          <p className="text-gray-500 text-center py-10">No documents yet. Upload a PDF to get started.</p>
        ) : (
          <div className="space-y-3">
            {documents.map(doc => (
              <div key={doc.id} className="bg-gray-900 rounded-xl p-5 border border-gray-800 flex items-center justify-between">
                <div className="flex items-start gap-4">
                  <FileText className="text-violet-400 mt-1 flex-shrink-0" size={22} />
                  <div>
                    <p className="font-medium">{doc.title}</p>
                    <p className="text-gray-500 text-sm">
                      {formatSize(doc.fileSize)} · {doc.pageCount ? `${doc.pageCount} pages` : 'processing...'}
                    </p>
                    <span className={`text-xs font-medium ${statusColor(doc.status)}`}>
                      {doc.status}
                    </span>
                  </div>
                </div>
                <div className="flex items-center gap-3">
                  {doc.status === 'READY' && (
                    <button
                      onClick={() => navigate(`/chat/${doc.id}`)}
                      className="flex items-center gap-2 bg-violet-600 hover:bg-violet-700 text-white px-4 py-2 rounded-lg text-sm transition"
                    >
                      <MessageSquare size={16} />
                      Chat
                    </button>
                  )}
                  <button
                    onClick={() => handleDelete(doc.id)}
                    className="text-gray-500 hover:text-red-400 transition"
                  >
                    <Trash2 size={18} />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </main>
    </div>
  )
}
