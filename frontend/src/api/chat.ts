import api from './client'

export interface SourceReference {
  chunkId: number
  pageNumber: number
  excerpt: string
}

export interface ChatMessage {
  id: number
  role: 'USER' | 'ASSISTANT'
  content: string
  sources: SourceReference[]
  createdAt: string
}

export const sendMessage = (documentId: number, question: string, sessionId?: number) =>
  api.post<ChatMessage>(`/documents/${documentId}/chat`, { question, sessionId })

export const getSessionMessages = (documentId: number, sessionId: number) =>
  api.get<ChatMessage[]>(`/documents/${documentId}/chat/sessions/${sessionId}/messages`)

export const streamMessage = (documentId: number, question: string, sessionId?: number) => {
  const token = localStorage.getItem('token')
  return new EventSource(
    `/api/documents/${documentId}/chat/stream?token=${token}`,
    { withCredentials: true }
  )
}
