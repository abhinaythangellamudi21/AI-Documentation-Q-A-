import React, { useState, useEffect, useRef } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { ArrowLeft, Send, FileText, BookOpen } from 'lucide-react'
import ReactMarkdown from 'react-markdown'
import { sendMessage, ChatMessage } from '../api/chat'
import { getDocument, Document } from '../api/documents'

export default function ChatPage() {
  const { documentId } = useParams<{ documentId: string }>()
  const [document, setDocument] = useState<Document | null>(null)
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [question, setQuestion] = useState('')
  const [loading, setLoading] = useState(false)
  const [sessionId, setSessionId] = useState<number | undefined>()
  const [showSources, setShowSources] = useState<number | null>(null)
  const messagesEndRef = useRef<HTMLDivElement>(null)
  const navigate = useNavigate()

  useEffect(() => {
    getDocument(Number(documentId)).then(({ data }) => setDocument(data))
  }, [documentId])

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  const handleSend = async () => {
    if (!question.trim() || loading) return
    const q = question.trim()
    setQuestion('')
    setLoading(true)

    const userMsg: ChatMessage = {
      id: Date.now(), role: 'USER', content: q, sources: [], createdAt: new Date().toISOString()
    }
    setMessages(prev => [...prev, userMsg])

    try {
      const { data } = await sendMessage(Number(documentId), q, sessionId)
      setMessages(prev => [...prev, data])
      if (!sessionId) setSessionId(data.id)
    } catch {
      setMessages(prev => [...prev, {
        id: Date.now(), role: 'ASSISTANT',
        content: 'Sorry, something went wrong. Please try again.',
        sources: [], createdAt: new Date().toISOString()
      }])
    } finally {
      setLoading(false)
    }
  }

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); handleSend() }
  }

  return (
    <div className="h-screen bg-gray-950 text-white flex flex-col">
      <nav className="border-b border-gray-800 px-6 py-4 flex items-center gap-4">
        <button onClick={() => navigate('/dashboard')} className="text-gray-400 hover:text-white transition">
          <ArrowLeft size={20} />
        </button>
        <FileText className="text-violet-400" size={20} />
        <div>
          <p className="font-medium">{document?.title}</p>
          <p className="text-gray-500 text-xs">{document?.pageCount} pages</p>
        </div>
      </nav>

      <div className="flex-1 overflow-y-auto px-4 py-6 space-y-6 max-w-3xl mx-auto w-full">
        {messages.length === 0 && (
          <div className="text-center py-20">
            <BookOpen className="mx-auto text-gray-600 mb-4" size={48} />
            <p className="text-gray-400 text-lg font-medium">Ask anything about this document</p>
            <p className="text-gray-600 text-sm mt-2">I'll answer based on the document content and cite page numbers</p>
          </div>
        )}

        {messages.map(msg => (
          <div key={msg.id} className={`flex ${msg.role === 'USER' ? 'justify-end' : 'justify-start'}`}>
            <div className={`max-w-[80%] ${msg.role === 'USER'
              ? 'bg-violet-600 rounded-2xl rounded-tr-sm px-4 py-3'
              : 'bg-gray-900 border border-gray-800 rounded-2xl rounded-tl-sm px-5 py-4'}`}
            >
              {msg.role === 'ASSISTANT' ? (
                <>
                  <ReactMarkdown className="prose prose-invert prose-sm max-w-none">
                    {msg.content}
                  </ReactMarkdown>
                  {msg.sources?.length > 0 && (
                    <div className="mt-3 pt-3 border-t border-gray-700">
                      <button
                        onClick={() => setShowSources(showSources === msg.id ? null : msg.id)}
                        className="text-xs text-violet-400 hover:text-violet-300 transition"
                      >
                        {showSources === msg.id ? 'Hide' : 'View'} {msg.sources.length} source{msg.sources.length > 1 ? 's' : ''}
                      </button>
                      {showSources === msg.id && (
                        <div className="mt-2 space-y-2">
                          {msg.sources.map(src => (
                            <div key={src.chunkId} className="bg-gray-800 rounded-lg p-3 text-xs">
                              <span className="text-violet-400 font-medium">Page {src.pageNumber}</span>
                              <p className="text-gray-400 mt-1">{src.excerpt}</p>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                  )}
                </>
              ) : (
                <p className="text-sm">{msg.content}</p>
              )}
            </div>
          </div>
        ))}

        {loading && (
          <div className="flex justify-start">
            <div className="bg-gray-900 border border-gray-800 rounded-2xl rounded-tl-sm px-5 py-4">
              <div className="flex gap-1 items-center">
                <span className="w-2 h-2 bg-violet-400 rounded-full animate-bounce" style={{ animationDelay: '0ms' }} />
                <span className="w-2 h-2 bg-violet-400 rounded-full animate-bounce" style={{ animationDelay: '150ms' }} />
                <span className="w-2 h-2 bg-violet-400 rounded-full animate-bounce" style={{ animationDelay: '300ms' }} />
              </div>
            </div>
          </div>
        )}

        <div ref={messagesEndRef} />
      </div>

      <div className="border-t border-gray-800 px-4 py-4">
        <div className="max-w-3xl mx-auto flex gap-3">
          <textarea
            value={question}
            onChange={e => setQuestion(e.target.value)}
            onKeyDown={handleKeyDown}
            placeholder="Ask a question about this document..."
            rows={1}
            className="flex-1 bg-gray-900 border border-gray-700 text-white rounded-xl px-4 py-3 focus:outline-none focus:border-violet-500 resize-none text-sm"
          />
          <button
            onClick={handleSend}
            disabled={!question.trim() || loading}
            className="bg-violet-600 hover:bg-violet-700 disabled:opacity-40 text-white p-3 rounded-xl transition"
          >
            <Send size={20} />
          </button>
        </div>
        <p className="text-gray-600 text-xs text-center mt-2">Press Enter to send · Shift+Enter for new line</p>
      </div>
    </div>
  )
}
