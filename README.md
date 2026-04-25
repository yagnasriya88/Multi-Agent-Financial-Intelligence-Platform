# Multi-Agent Financial Intelligence Platform

A production-grade multi-agent AI system where financial analysts can upload annual reports, 10-K filings, and earnings call transcripts — then ask complex multi-step questions that require reasoning across multiple documents AND live market context.

## Architecture

```
┌────────────────────────────────────────────────────────────────────────┐
│                        React 18 + Tailwind CSS                        │
│  ┌──────────┐  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │ Document  │  │    Chat      │  │ Agent Trace  │  │   Alerts     │  │
│  │ Library   │  │  Interface   │  │   Viewer     │  │  Dashboard   │  │
│  └──────────┘  └──────────────┘  └──────────────┘  └──────────────┘  │
│              SSE Streaming │ REST API                                  │
└────────────────────────────┼──────────────────────────────────────────┘
                             │
┌────────────────────────────┼──────────────────────────────────────────┐
│              Spring Boot 3.3 + Spring AI 1.x                          │
│                            │                                          │
│  ┌─────────────────────────▼─────────────────────────────┐           │
│  │              ORCHESTRATOR AGENT                        │           │
│  │   Decomposes queries → dispatches to specialists      │           │
│  │              (GPT-4o planning)                         │           │
│  └──────────┬──────────────────────────┬─────────────────┘           │
│             │                          │                              │
│  ┌──────────▼──────────┐   ┌──────────▼──────────────┐              │
│  │   DOCUMENT AGENT    │   │  MARKET NEWS AGENT      │              │
│  │                     │   │                         │              │
│  │ Tools:              │   │ Tools:                  │              │
│  │ • semantic_search   │   │ • fetch_news            │              │
│  │ • get_doc_metadata  │   │ • get_price_history     │              │
│  │ • compare_documents │   │ • detect_sentiment      │              │
│  └─────────┬───────────┘   └────────────┬────────────┘              │
│            │                            │                            │
│  ┌─────────▼────────────────────────────▼────────────────┐          │
│  │           JWT Auth · Redis Cache · Trace Logger        │          │
│  └───────────────────────────────────────────────────────┘          │
└──────┬─────────────┬──────────────┬──────────────────────────────────┘
       │             │              │
┌──────▼──────┐ ┌────▼────┐ ┌──────▼──────┐
│ PostgreSQL  │ │  Redis  │ │    MinIO    │
│ + PGVector  │ │  Cache  │ │  (S3-like)  │
│             │ │         │ │  File Store │
└─────────────┘ └─────────┘ └─────────────┘
```

## Tech Stack

| Layer          | Technology                                    |
|----------------|-----------------------------------------------|
| Frontend       | React 18, Tailwind CSS, Vite                  |
| Backend        | Java 21, Spring Boot 3.3, Spring AI 1.x       |
| LLM            | OpenAI GPT-4o (chat), text-embedding-3-small  |
| Vector DB      | PostgreSQL + PGVector (HNSW index)            |
| Object Storage | MinIO (S3-compatible)                         |
| Cache          | Redis 7                                       |
| Auth           | Spring Security + JWT                         |
| Observability  | Micrometer, Prometheus, Grafana, JSON logging |
| Containers     | Docker Compose with profiles                  |

## Key Features

- **Multi-Agent Orchestration** — Orchestrator + Document + Market News agents with agentic tool-calling
- **Document Ingestion Pipeline** — PDF/DOCX/TXT upload → MinIO storage → text extraction → smart chunking → embedding → PGVector
- **Real-time SSE Streaming** — Token-by-token response streaming with blinking cursor UX
- **Full Agent Traceability** — Every query gets a UUID trace ID; every tool call is logged to PostgreSQL
- **Citation-backed Answers** — Source attribution with document name, page number, and section
- **Proactive Alerts** — Watchlist rules trigger when document content + market sentiment match conditions
- **Deduplication** — SHA-256 file hashing prevents re-ingesting identical documents
- **Embedding Cache** — Redis caches computed embeddings to avoid redundant OpenAI calls

## Project Structure

```
├── docker-compose.yml           # Infrastructure + app + observability
├── .env.example                 # Environment variable template
├── infra/
│   └── prometheus.yml           # Prometheus scrape config
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/com/finai/platform/
│       ├── FinancialIntelligenceApplication.java
│       ├── config/              # Security, Redis, MinIO, Async, CORS
│       ├── controller/          # REST endpoints (Auth, Document, Chat, Trace, Alert)
│       ├── dto/                 # Request/Response DTOs
│       ├── entity/              # JPA entities
│       ├── repository/          # Spring Data JPA repositories
│       ├── security/            # JWT provider, filter, UserDetailsService
│       ├── service/             # Business logic (Document, Ingestion, Chat, Alert, Auth, Embedding, Chunking, MinIO)
│       ├── agent/               # OrchestratorAgent, DocumentAgent, MarketNewsAgent
│       │   └── tools/           # SemanticSearch, DocumentMetadata, DocumentCompare, FetchNews, PriceHistory, SentimentAnalysis
│       └── exception/           # Global exception handler
└── frontend/
    ├── Dockerfile
    ├── nginx.conf
    ├── package.json
    └── src/
        ├── api.js               # Axios API client
        ├── App.jsx              # Router + auth guards
        ├── context/AuthContext.jsx
        ├── components/Layout.jsx
        └── pages/
            ├── LoginPage.jsx
            ├── DocumentLibrary.jsx
            ├── ChatInterface.jsx
            ├── AgentTraceViewer.jsx
            └── AlertsDashboard.jsx
```

## Quick Start

### Prerequisites

- Docker & Docker Compose
- OpenAI API Key

### 1. Clone and Configure

```bash
cp .env.example .env
# Edit .env and set your OPENAI_API_KEY
```

### 2. Start Infrastructure

```bash
# Start PostgreSQL (PGVector), Redis, MinIO
docker compose --profile core up -d
```

### 3. Run Backend (Development)

```bash
cd backend
./mvnw spring-boot:run
```

The backend starts on `http://localhost:8081`.

### 4. Run Frontend (Development)

```bash
cd frontend
npm install
npm run dev
```

The frontend starts on `http://localhost:5173`.

### 5. Full Stack (Docker)

```bash
# Build and run everything
docker compose --profile app up --build -d

# Optional: Add Prometheus + Grafana
docker compose --profile obs up -d
```

| Service    | URL                        |
|------------|----------------------------|
| Frontend   | http://localhost:3000       |
| Backend    | http://localhost:8081       |
| MinIO UI   | http://localhost:9001       |
| Prometheus | http://localhost:9090       |
| Grafana    | http://localhost:3001       |

### Default Credentials

- **App**: `admin` / `admin123`
- **MinIO**: `minioadmin` / `minioadmin123`
- **Grafana**: `admin` / `admin`

## API Endpoints

| Method | Endpoint                          | Description                 |
|--------|-----------------------------------|-----------------------------|
| POST   | `/api/auth/login`                 | JWT login                   |
| POST   | `/api/auth/register`              | Register new user           |
| POST   | `/api/documents/upload`           | Upload document             |
| GET    | `/api/documents`                  | List all documents          |
| GET    | `/api/documents/{id}/status`      | Check ingestion status      |
| GET    | `/api/documents/{id}/chunks`      | View extracted chunks       |
| POST   | `/api/chat/stream`                | SSE streaming chat          |
| GET    | `/api/chat/{sessionId}/history`   | Chat history                |
| DELETE | `/api/chat/{sessionId}`           | Delete session              |
| GET    | `/api/agents/trace/{queryId}`     | Agent reasoning trace       |
| POST   | `/api/alerts/rules`               | Create watchlist rule       |
| GET    | `/api/alerts/rules`               | List rules                  |
| GET    | `/api/alerts`                     | List triggered alerts       |

## Example Queries

These demonstrate multi-agent reasoning across documents + market data:

1. **"What are the key risk factors mentioned in the latest 10-K filing for AAPL?"**
   → Document Agent searches uploaded files, returns cited excerpts

2. **"Compare the revenue growth guidance between AAPL and MSFT annual reports"**
   → Document Agent uses `compare_documents` tool across two filings

3. **"Is there any conflict between TSLA's earnings report and recent market news?"**
   → Orchestrator dispatches to both Document Agent and Market News Agent, then synthesizes

4. **"What's the market sentiment around NVDA this week, and does it align with their risk disclosures?"**
   → Market News Agent fetches news + sentiment, Document Agent retrieves risk sections, Orchestrator compares

## Observability

Every query generates a unique `traceId` (UUID) that propagates through:
- All agent dispatches and tool calls
- Every database write (agent_traces table)
- Structured JSON logs (via logstash-logback-encoder)
- MDC context for correlated log lines

View traces in the **Agent Trace Viewer** UI or query the API:
```bash
curl -H "Authorization: Bearer <token>" http://localhost:8081/api/agents/trace/<queryId>
```

## License

MIT
