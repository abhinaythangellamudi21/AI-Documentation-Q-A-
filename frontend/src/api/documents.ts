import api from './client'

export interface Document {
  id: number
  title: string
  originalFilename: string
  fileSize: number
  pageCount: number
  status: 'PENDING' | 'PROCESSING' | 'READY' | 'FAILED'
  createdAt: string
  processedAt: string
}

export const uploadDocument = (file: File, onProgress?: (pct: number) => void) => {
  const form = new FormData()
  form.append('file', file)
  return api.post<Document>('/documents', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: e => onProgress?.(Math.round((e.loaded * 100) / (e.total ?? 1)))
  })
}

export const getDocuments = () => api.get<Document[]>('/documents')
export const getDocument = (id: number) => api.get<Document>(`/documents/${id}`)
export const deleteDocument = (id: number) => api.delete(`/documents/${id}`)
export const shareDocument = (id: number) =>
  api.post<{ token: string; url: string }>(`/documents/${id}/share`)
