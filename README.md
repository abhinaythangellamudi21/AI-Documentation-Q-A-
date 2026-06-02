# DocMind AI — Chat with your Documents

> Upload any PDF and ask questions in plain English. Powered by Claude AI and pgvector for semantic search.

![Java](https://img.shields.io/badge/Java-17-orange?style=flat-square&logo=java)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-brightgreen?style=flat-square&logo=springboot)
![React](https://img.shields.io/badge/React-18-blue?style=flat-square&logo=react)
![TypeScript](https://img.shields.io/badge/TypeScript-5.3-blue?style=flat-square&logo=typescript)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-pgvector-336791?style=flat-square&logo=postgresql)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=flat-square&logo=docker)

---

## What It Does

1. **Upload** a PDF document
2. The system **extracts text**, splits it into chunks, and generates **vector embeddings**
3. **Ask questions** in natural language
4. The AI finds the most relevant chunks using **cosine similarity search** (pgvector)
5. Claude AI generates an answer **strictly from the document**, with page citations
6. Answers stream back in real-time via **Server-Sent Events**

---

## Architecture

```
React Frontend  →  Spring Boot API  →  RAG Pipeline
                                            │
                                    Embed query (OpenAI)
                                            │
                                    pgvector similarity search
                                            │
                                    Build context from top-5 chunks
                                            │
                                    Claude API → streamed answer
```

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Spring Boot 3.2, Spring Security, Spring Data JPA |
| AI / RAG | Claude API (Anthropic), OpenAI Embeddings, pgvector |
| Database | PostgreSQL 16 + pgvector extension |
| File Storage | MinIO (S3-compatible) |
| PDF Parsing | Apache PDFBox |
| Frontend | React 18, TypeScript, Tailwind CSS |
| Streaming | Server-Sent Events (SSE) |
| Auth | JWT (JJWT) |
| DevOps | Docker, Docker Compose |
| API Docs | Swagger / OpenAPI |

---

## Run Locally (One Command)

### Prerequisites
- Docker & Docker Compose
- Anthropic API key
- OpenAI API key (for embeddings)

```bash
# 1. Clone
git clone https://github.com/YOUR_USERNAME/ai-doc-qa.git
cd ai-doc-qa

# 2. Add API keys
cp .env.example .env
# Edit .env and add your ANTHROPIC_API_KEY and OPENAI_API_KEY

# 3. Start everything
docker compose up --build

# App runs at:
# Frontend: http://localhost:3000
# Backend API: http://localhost:8080
# Swagger UI: http://localhost:8080/swagger-ui.html
# MinIO Console: http://localhost:9001
```

---

## API Endpoints

```
POST   /api/auth/register          Register a new user
POST   /api/auth/login             Login, get JWT token

POST   /api/documents              Upload a PDF
GET    /api/documents              List all documents
GET    /api/documents/{id}         Get document status
DELETE /api/documents/{id}         Delete document
POST   /api/documents/{id}/share   Generate shareable link

POST   /api/documents/{id}/chat          Ask a question
POST   /api/documents/{id}/chat/stream   Ask with SSE streaming
GET    /api/documents/{id}/chat/sessions/{sid}/messages  Chat history
```

Full docs: `http://localhost:8080/swagger-ui.html`

---

## Key Technical Highlights

### RAG Pipeline (Retrieval-Augmented Generation)
Documents are split into 500-word chunks with 50-word overlap to preserve context across boundaries. Each chunk is embedded using OpenAI's `text-embedding-3-small` model and stored as a 1536-dimension vector in PostgreSQL using the pgvector extension. At query time, the user's question is embedded and the top-5 most similar chunks are retrieved using cosine distance (`<=>` operator).

### Streaming Responses
AI responses stream token-by-token from Claude's API to the browser via Spring's `Flux<String>` and Server-Sent Events — the same pattern used by ChatGPT.

### Async Document Processing
PDF ingestion runs asynchronously (`@Async`) so the API responds immediately after upload while chunking and embedding happen in the background. Document status is polled from the frontend.

---

## Project Structure

```
ai-doc-qa/
├── backend/
│   └── src/main/java/com/aidocqa/backend/
│       ├── controller/     # REST endpoints
│       ├── service/        # Business logic, RAG, PDF processing
│       ├── repository/     # JPA + native pgvector queries
│       ├── entity/         # JPA entities
│       ├── dto/            # Request/Response objects
│       ├── security/       # JWT filter, JwtService
│       ├── config/         # Spring Security, WebClient, CORS
│       └── exception/      # Global error handling
├── frontend/
│   └── src/
│       ├── pages/          # Login, Dashboard, Chat
│       ├── api/            # Axios API client
│       ├── context/        # AuthContext
│       └── components/     # Reusable UI
├── scripts/
│   └── init.sql            # pgvector extension setup
├── docker-compose.yml
└── .env.example
```

---

## Skills Demonstrated

- **Java / Spring Boot** — REST API, JPA/Hibernate, Spring Security, Async processing
- **RAG Architecture** — Vector embeddings, pgvector cosine similarity, prompt engineering  
- **AI Integration** — Claude API (streaming + standard), OpenAI Embeddings API
- **PostgreSQL** — pgvector extension, native SQL queries
- **React + TypeScript** — Context API, streaming UI, drag-and-drop file upload
- **Docker** — Multi-service Compose setup, production Nginx config
- **Security** — JWT auth, BCrypt hashing, CORS, role-based access

---

## Author

**Abhinay Thangellamudi** — Java Full Stack Developer  
[LinkedIn](https://www.linkedin.com/in/abhinaythangellamudi/) · [GitHub](https://github.com/abhinaythangellamudi21)
