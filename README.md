# Nexora Workforce Intelligence & AI Platform

**Workforce operations, predictive analytics, and evidence-grounded HR assistance.**

Nexora Technologies is a **fictional company** used for this engineering portfolio. This repository is not an internal system of a real employer. It evolves the existing Employee Intelligence Platform; it does not replace it with a new application.

> **Engineering status — reviewed 26 December 2026:** Latest changes this session: backend unit tests verified (112 pass excluding DB-dependent tests); `NotificationIntegrationTest` and `EmployeeIntelligenceApiApplicationTests` require PostgreSQL + pgvector and did not run locally. CI already provides a `pgvector/pgvector:pg17` service container. Earlier (22 December 2026): Docker Compose, PostgreSQL/pgvector, FastAPI ML, Spring Boot, Angular, RAG, MCP, and the live Employee 360/risk flow exercised locally; backend suite 128 tests; Ollama/RAG live; LangChain4j agent live after warm. Real OIDC identity, production deployment, and multi-user MCP caller identity remain outstanding. Docker Compose, PostgreSQL/pgvector, FastAPI ML, Spring Boot, Angular, RAG, MCP, and the live Employee 360/risk flow have been exercised locally. The backend suite passes 128 tests. Ollama/RAG is live; the LangChain4j agent is live after the Ollama runner is warm. Real OIDC identity, production deployment, and multi-user MCP caller identity remain outstanding. See [Limitations](#limitations) before running a demonstration.

Status vocabulary used throughout:

- **IMPLEMENTED:** a bounded capability has implementation and verification evidence; this does not certify the whole platform.
- **IN PROGRESS:** code or configuration exists, but functionality, integration, or verification is incomplete.
- **PLANNED:** an architectural direction, not an available product feature.

## Executive Summary

Nexora is a production-oriented enterprise Workforce Intelligence & AI Platform combining employee operations, workforce analytics, Python-based predictions, and document-grounded assistance. Angular provides the user interface; Java/Spring Boot owns business APIs and authorization; PostgreSQL stores transactional data and pgvector supports semantic retrieval. FastAPI serves Scikit-learn models. Ollama and LangChain4j provide LLM, embedding, RAG, and tool-using agent foundations. A separate MCP server exposes selected enterprise capabilities.

The target architecture extends these foundations with **Kafka, Redis, GraphQL, selective gRPC, observability, and DevSecOps**. Kafka has a database-backed outbox, an opt-in development publisher, a versioned notification contract, and an idempotent notification consumer; real domain event producers, broker operations, DLQ operations, and replay remain incomplete. Redis is an opt-in dashboard cache. Security and AI security are explicit engineering workstreams, with existing RBAC controls and significant remaining verification work.

The business objective is decision support with traceable evidence, not automated employment decisions. No prediction should independently determine compensation, promotion, performance action, or termination.

## Business Problem

Workforce decisions often require reconciling fragmented employee records, aggregate statistics, predictive signals, and policy documents. Separate dashboards and opaque model outputs can obscure data provenance and create inconsistent access to sensitive information.

The platform brings those concerns into a common workflow: find an employee, inspect relevant workforce context, request an explicitly limited prediction, and consult policy evidence. The enterprise design must also explain who accessed the information, which model or document informed the result, and what requires human review.

## Business Capabilities

| Capability | Status | Current scope |
| --- | --- | --- |
| Employee Management | IMPLEMENTED | Tenant-scoped create, read, update, delete, search, filtering, bounded pagination, allowlisted deterministic sorting, accessible Angular edit/delete controls, and loading/empty/error states; backend and frontend checks pass |
| Employee 360 | IMPLEMENTED | Tenant-scoped profile, employment/compensation/performance fields, live risk signals, model limitations, bounded audit timeline, loading/empty/error states, and decision-support disclosure |
| Workforce Analytics | IMPLEMENTED | Tenant-scoped snapshot dashboard with employee totals, labeled attrition distribution/rate, average age/income, department and performance distributions, deterministic database aggregation, cache invalidation, and explicit decision-support limitations |
| Attrition Prediction | IMPLEMENTED | Validated FastAPI and Spring contracts, persisted classifier/threshold inference, bounded upstream timeouts, prediction metadata/audit, model limitations, authorization, and accessible Angular loading/error/decision-support states |
| Salary Prediction | IMPLEMENTED | Leakage-safe random-forest regression with aligned Java/FastAPI contracts, strict ranges, artifact metadata/metrics/limitations, bounded upstream handling, audit metadata, and accessible Angular states |
| Performance Prediction | IMPLEMENTED | Leakage-safe classifier with strict Java/FastAPI contracts, class-probability validation, artifact metadata/metrics/limitations, audit metadata, bounded failures, and accessible Angular distribution/decision-support states |
| Promotion Prediction | IMPLEMENTED | Deterministic rule-based readiness contract, threshold/rule consistency validation, artifact metadata, audit metadata, and accessible Angular states; live Spring/FastAPI contract verified |
| Workforce Risk Intelligence | IMPLEMENTED | Live deterministic composite with formula/version metadata, LOW/MEDIUM/HIGH interpretation, provenance, limitation deduplication, and bounded 360/risk UI |
| HR Knowledge Assistant / RAG | IMPLEMENTED | Document ingestion, hybrid semantic retrieval, source/similarity contract, Ollama chat/embeddings, and live policy answer verification; quality and adversarial validation remain ongoing |
| Agentic AI | IMPLEMENTED | LangChain4j tool registration and live warm Ollama endpoint verified; employee, attrition, and HR policy tools are registered with a 120-second execution budget and 8-call limit; cold-start timing and broader adversarial/tool coverage remain |
| MCP | IMPLEMENTED | Seven tools map to existing Spring endpoints; local SDK/streamable HTTP handshake, employee retrieval, role filtering, bounded timeouts, and loopback deployment verified; caller-specific identity remains outstanding |
| AI Reports / Real-Time Alerts | IN PROGRESS | Tenant-scoped persisted employee/department/workforce reports, report UI, status, limitations, and human-review state exist; AI generation, progress events, and real domain producers remain |
| Audit | IN PROGRESS | Selected events, persistence, paged reads and UI; coverage/durability incomplete |
| AI Governance | IN PROGRESS | Version/limitation metadata and decision-support disclosures; review/override workflow planned |

## Architecture

### Current deployment boundaries

The Spring application is a modular-monolith foundation, not a fleet of independently deployed business services. Its internal boundaries still need cleanup. ML inference and MCP are separate Python processes. No dedicated gateway or identity service is shipped.

```mermaid
flowchart LR
    UI[Angular application] --> API[Spring Boot REST API]
    API --> EMP[Employee and analytics modules]
    API --> ML[FastAPI prediction process]
    API --> AI[RAG and agent modules]
    API --> AUD[Audit module]
    EMP --> PG[(PostgreSQL)]
    AUD --> PG
    AI --> VEC[(pgvector in PostgreSQL)]
    AI --> OLL[Ollama chat and embeddings]
    ML --> ART[Persisted model artifacts]
    CLIENT[MCP client] --> MCP[Python MCP server]
    MCP --> API
```

These arrows describe implemented call paths, not proof of a currently healthy integrated deployment. The Java agent currently uses in-process tools; it is not demonstrated as an MCP-backed agent.

### Target evolution — PLANNED additions

```mermaid
flowchart TD
    UI[Angular] --> GW[API Gateway or BFF - planned]
    GW --> EMP[Employee APIs]
    GW --> ML[ML and model registry]
    GW --> AI[AI orchestration]
    EMP --> PG[(PostgreSQL)]
    AI --> VEC[(pgvector)]
    AI --> LLM[Ollama or approved LLM]
    AI -. controlled tools .-> MCP[MCP]
    EMP -. selected events .-> K[Optional Kafka broker and notification consumer]
    ML -. prediction events .-> K
    K --> AN[Analytics consumers - planned]
    K --> N[Notification consumer and persistence foundation]
    K --> AU[Audit consumers - planned]
    N --> RT[SSE or WebSocket - planned]
    RT --> UI
    EMP -. cache and limits .-> R[(Redis - planned)]
    GW -. telemetry .-> OBS[Metrics and tracing - planned]
    AI -. telemetry .-> OBS
    K -. telemetry .-> OBS
```

## Architecture Principles

- **Domain-driven boundaries:** isolate employee, prediction, knowledge, and audit responsibilities before extracting deployable services.
- **API-first design:** preserve REST contracts and introduce explicit DTO validation; GraphQL is reserved for justified aggregation.
- **Event-driven architecture:** publish meaningful business events, not every read or internal method call. The audit outbox publisher, optional local broker, and notification consumer foundation exist; domain event producers and broker operations remain incomplete.
- **Asynchronous processing:** reserve background jobs for reports, ingestion, and notifications; return synchronous results when the caller needs them immediately.
- **Least privilege and zero-trust principles:** backend authorization is authoritative. Network location, an LLM response, or a frontend role check must not grant access. Full enforcement remains in progress.
- **Observability and resilience:** failures should be diagnosable and dependency failures isolated. Comprehensive telemetry and resilience policies remain planned.
- **Testability:** verify boundary behavior, invalid input, authorization, and dependency failure, not only object construction.
- **Cloud readiness:** prefer portable runtime configuration, containers, and managed-service interfaces over cloud-specific business logic.

## Technology Stack

The table lists technologies present in source/configuration, not a blanket deployment certification.

| Category | Technology | Purpose |
| --- | --- | --- |
| Backend | Java 21 target, Spring Boot 4.0.10, Spring MVC | Business REST API and service orchestration |
| Persistence | Spring Data JPA, Hibernate, JDBC | Entity persistence and vector SQL |
| Security | Spring Security, OAuth2 Resource Server | JWT validation configuration and role checks |
| Database | PostgreSQL 17, pgvector | Employee/audit records and embeddings |
| Schema | Spring Boot Flyway starter, scripts V1–V7 | Fresh migrations, V3-to-V7 upgrade, notification and report schemas tested in isolated PostgreSQL schemas |
| Frontend | Angular 21.2, TypeScript 5.9, RxJS | Routed application and API interaction |
| Frontend runtime | Angular SSR, Express | Server output and prerendering configuration |
| ML | Python, Pandas, NumPy, Scikit-learn | Training and versioned data-only JSON predictors; NumPy inference |
| ML API | FastAPI, Pydantic, Uvicorn | Validated prediction contracts, liveness/readiness and HTTP serving |
| GenAI | Ollama, LangChain4j | Chat, embeddings, retrieval and tool calling |
| Tools | Python MCP SDK, Requests | MCP-to-backend tool adapter |
| Tests | JUnit, Mockito, Spring security tests, Pytest, Vitest | Backend, ML and frontend checks |
| Packaging | Maven Wrapper, npm lockfile, Docker, Compose | Reproducible builds and local service definitions |
| API description | Springdoc/OpenAPI dependency | API documentation integration; compatibility needs verification |
| Legacy demo | Streamlit | Separate attrition-only UI, not the primary enterprise frontend |

GraphQL, gRPC, Grafana, Testcontainers, and full release security gates remain target additions. Actuator, Micrometer, Prometheus exposure, bounded ML/RAG/outbox/report counters, the transactional outbox, opt-in Kafka publisher, versioned notification consumer foundation, and selected Redis caching are implemented for this slice. See [Observability and DevSecOps](docs/observability-devsecops.md) for metric names, correlation-aware audit/log guidance, CI jobs, and required external services.

## Microservices

| Current boundary | Purpose and responsibilities | APIs | Database/artifacts | Events | Dependencies |
| --- | --- | --- | --- | --- | --- |
| Spring Boot process | Employee lifecycle, summary analytics, authorization, ML proxy, risk, RAG, agent, audit and notification modules | `/api/employees`, `/api/dashboard`, `/api/ml`, `/api/ai`, `/api/rag`, `/api/agent`, `/api/audit`, `/api/notifications` | PostgreSQL `employee`, `rag_documents`, `audit_events`, `outbox_events`, `notifications` | Audit outbox and opt-in publisher plus versioned notification envelope/consumer; no current risk/report producers; broker operations remain unfinished | PostgreSQL/pgvector, FastAPI, Ollama; optional Kafka |
| FastAPI process | Prediction inference and model loading | `/predict` and salary/performance/promotion variants | Files in `ml-service/models/` | None | Python ML stack and compatible artifacts |
| MCP process | Expose selected backend capabilities to MCP clients | Streamable HTTP tools on port 8001 | None owned | None | MCP SDK and Spring API |
| Angular application | Workforce navigation, forms, tables, intelligence screens, and notification UI | Consumes Spring REST APIs and the notification SSE stream | Browser auth state; no business database | Notification panel/page, read-state actions, and reconnecting SSE client | Spring API |

Gateway/BFF, identity integration, reporting, knowledge, AI orchestration, analytics, notification, and audit service extraction are incremental design options. Extraction requires ownership, load, or deployment independence to justify the operational cost.

## Machine Learning

### Dataset and methodology

The existing dataset is [employee_data.csv](ml-service/data/raw/employee_data.csv), identified by the project as synthetic IBM HR data. It is not Nexora employment history. Preserve its provenance; do not relabel it as observed company data or fabricate missing outcome labels.

Salary and performance trainers split raw rows into deterministic **60/20/20 train/validation/test** partitions before fitting preprocessing. Categorical features use one-hot encoding with unknown-category handling; numeric features pass through the pipeline. Metadata records dataset hash, feature list, split indices, seeds, algorithm, library version, and metrics.

| Model | Current approach | Evaluation and limitations |
| --- | --- | --- |
| Attrition | Existing logistic-regression weights in JSON; `Yes` score compared with **0.55** | Threshold is stored in the JSON artifact; selection provenance and independent final evaluation need review before asserting validation-only tuning |
| Salary | RandomForestRegressor; target `MonthlyIncome` excluded from inputs | Validation/test MAE, RMSE and R² recorded; no calibrated prediction interval or external-validity claim |
| Performance | RandomForestClassifier; target `PerformanceRating` excluded | Accuracy, balanced accuracy and macro F1 recorded; `PercentSalaryHike` may be an outcome proxy, so temporal leakage needs investigation |
| Promotion | Four deterministic readiness rules | No observed promotion label; score is not a learned/calibrated probability. API explicitly requires `PerformanceRating` |

Current fixed salary/performance configurations do not fit on held-out partitions. Repeated development against test metrics would still compromise the holdout: future tuning must use training/validation only, with a frozen final test evaluation. Protected characteristics and correlated proxies require explicit fairness/appropriateness review.

### Artifacts, versions and serving

Inference now uses **one complete JSON artifact per model**. The models directory contains only `employee_attrition_model.json`, `employee_salary_model.json`, `employee_performance_model.json`, and `employee_promotion_model.json`. The first three contain preprocessing, learned coefficients/trees, schema version and metadata; promotion contains its explicitly untrained rule definitions and metadata. There are no companion pickle files, embedded pickle bytes, or runtime executable-object deserialization.

The existing trained predictors were converted without retraining or changing the employee dataset. Conversion parity was verified across all **1,470 existing rows**: salary/performance matched exactly; attrition probabilities differed by at most **2.22e-16**, with identical classification/threshold decisions. This checks serialization equivalence, not new generalization performance. Schema validation rejects unsupported model structures, malformed trees, duplicate keys and nonfinite values. Test fixtures also cover unknown categories and supported preprocessing configurations.

Salary and performance training is explicit, never triggered by prediction requests. Missing/incompatible artifacts yield a service-unavailable response for those models. All four model artifacts now load lazily through controlled JSON loaders; a missing attrition artifact no longer crashes FastAPI import, and `/ready` reports model-specific availability.

The lightweight Spring model registry reads all four JSON artifacts and exposes safe metadata including version, algorithm, dataset, training timestamp, dataset version hash, threshold where declared, evaluation metrics, artifact status, and limitations. It is not a model deployment lifecycle manager: an explicit deployed version/status is only reported when declared in the artifact. See [salary](docs/ml/salary-model.md), [performance](docs/ml/performance-model.md), [promotion](docs/ml/promotion-model.md), and [risk engine](docs/ai/risk-engine.md) notes. Earlier notes must be read alongside the limitations above.

## Generative AI

**IN PROGRESS.** Ollama is the configured local LLM/embedding runtime. Defaults are `llama3.2` for chat and `nomic-embed-text` for embeddings. LangChain4j integrates model calls, document retrieval, and in-process agent tools. PostgreSQL/pgvector stores embeddings; PostgreSQL remains the system of record.

Hybrid keyword/vector retrieval is now implemented through parameterized PostgreSQL full-text and pgvector score fusion with tenant scoping and bounded results. Reranking beyond this deterministic fusion, conversation persistence, comprehensive tool telemetry, and secure MCP-backed agent execution are not implemented. Neither a prompt instruction nor a source citation proves that an answer is correct or authorized.

## RAG Architecture

```mermaid
flowchart TD
    DOC[Trusted-directory policy documents] --> CHECK[Path, size and extension checks]
    CHECK --> CHUNK[Paragraph chunking]
    CHUNK --> EMB[Ollama embeddings]
    EMB --> PG[(Tenant-tagged pgvector rows)]
    Q[User question] --> QE[Question embedding]
    QE --> RET[Top-three cosine retrieval]
    PG --> RET
    RET --> CTX[Context with source metadata]
    CTX --> LLM[Ollama via LangChain4j]
    Q --> LLM
    LLM --> ANSWER[Answer plus sources and similarity scores]
```

The current ingestion path validates a trusted directory, file size, extensions, source metadata, and bounded chunk size/count, serializes metadata as JSON, and stores paragraph embeddings. Retrieval fuses PostgreSQL `plainto_tsquery` keyword relevance with pgvector cosine similarity, applies the current tenant and relevance boundaries, and returns bounded source scores. The prompt instructs the model to state when the documents contain insufficient information.

**Remaining:** transactional/versioned ingestion, deduplication, token-aware chunks, retrieval-quality evaluation fixtures, document-level permissions, and stronger prompt/data separation. An insufficient-context instruction is not a deterministic refusal mechanism. RAG tenant filtering exists in code but still requires dedicated migrated-database isolation tests.

## Agentic AI

`EmployeeAiAgent` uses LangChain4j `AiServices` with employee lookup, attrition-risk, and HR-policy tools. This is a real tool-registration foundation rather than a hard-coded chat response. The model may select available tools to answer a question; successful multi-step execution depends on the configured model and services and has not been certified end to end.

Example intended workflow for “What evidence should HR review for this employee?”:

1. Resolve an authorized employee identifier.
2. Retrieve the employee and request an attrition estimate.
3. Retrieve relevant policy only if needed.
4. Return a bounded explanation separating observed fields, predictions, and policy evidence.
5. Leave consequential decisions to a human.

Performance tools, persistent conversation memory, execution budgets, tool-specific authorization tests, and complete call tracing remain incomplete. No destructive employee tool is registered in the current agent.

## MCP

The Python server in [mcp-server/server.py](mcp-server/server.py) defines:

| Tool | Backend operation |
| --- | --- |
| `get_employee` | Read employee by ID |
| `assess_attrition_risk` | Read employee attrition-risk assessment |
| `search_hr_policy` | Submit a RAG question |
| `get_department_statistics` | Read dashboard summary |
| `search_employees` | Search the existing paged employee endpoint |
| `get_workforce_metrics` | Read dashboard workforce metrics |
| `list_reports` | Read persisted reports |

The adapter uses a configured Spring base URL, optional forwarded bearer token, per-tool bounded HTTP timeouts, a tool allowlist, and a configured role capability filter. The role and shared token do not identify individual MCP callers; caller-specific authentication/tenant propagation, rate limiting, sensitive-field filtering, and MCP execution auditing remain incomplete. The optional Compose `mcp` profile binds its published port to host loopback.

The Java agent's tools are currently in-process wrappers, not demonstrated MCP client calls. Secure agent-to-MCP integration and additional search/report tools are **PLANNED**. Authorization must be determined by verified identity and server policy, never by the LLM.

## Kafka

**IN PROGRESS — transactional outbox persistence, an opt-in Kafka publisher, a versioned notification envelope, an idempotent notification consumer, bounded listener retries, and configurable dead-letter topic routing are implemented; no broker or consumer is included in the default local stack.** Proposed initial event scope:

| Proposed topic | Producer | Consumer group proposal | Partition key |
| --- | --- | --- | --- |
| `employee.created`, `employee.updated`, `employee.deleted` | Employee module via transactional outbox | `workforce-analytics-v1`, `audit-v1` | Tenant + employee ID |
| `prediction.completed`, `risk.detected` | Prediction/risk orchestration | `risk-notifications-v1` | Tenant + employee ID |
| `document.uploaded` | Knowledge module | `document-ingestion-v1` | Tenant + document ID |
| `report.generated` | Report worker | `report-notifications-v1` | Tenant + report ID |

The current notification envelope is version 1 and contains only `schemaVersion`, an allowlisted `eventType` (`risk.detected`, `prediction.completed`, or `report.generated`), `eventId`, `tenantId`, and `recipientSubject`. Titles and bodies are selected server-side. Partition counts must follow measured workload. Ordering is per key, not global. See [notification events](docs/notifications/notification-events.md).

The audit write path stores the audit row and its outbox row in one transaction. The publisher uses stable outbox IDs as Kafka keys, PostgreSQL `SKIP LOCKED` claiming, bounded synchronous acknowledgements, and retryable unpublished rows. Publishing is disabled by default (`OUTBOX_PUBLISHER_ENABLED=false`) and becomes an at-least-once transport when enabled. The notification consumer uses bounded parsing, bounded persistence retries, configurable dead-letter topic routing, tenant/recipient/source-event deduplication, and fixed display text. Broker deployment, dead-letter replay tooling, and operational runbooks remain unfinished. Existing outbox messages are audit-only and are intentionally ignored as notification events; no risk-event producers have been invented. Interactive employee reads and predictions remain synchronous where appropriate.

## Security

**IN PROGRESS.** Spring Security supports a local/demo permit-all mode and a secure OAuth2 resource-server profile. Secure configuration requires an HTTPS issuer URI without credentials, query or fragment data, delegates JWT verification to that external issuer, and maps its `roles` claim into Spring authorities.

- Roles: `SUPER_ADMIN`, `HR_ADMIN`, `HR_MANAGER`, `HR_ANALYST`, `EMPLOYEE`.
- Employee reads, dashboard and most intelligence operations require HR roles in secure mode; mutations require administrator/manager roles. Audit and ingestion are more restricted. Endpoint policy is not identical for every operation.
- Angular guards and action visibility provide UX controls only. Browser-decoded JWT claims are not server-side signature verification.
- `TenantContext` reads `tenant_id`, then `organization`, then `tenant`; missing valid tenant identity is rejected in secure mode. Migration/backfill and cross-tenant database tests remain incomplete.
- Bean validation, parameterized SQL and ingestion path checks provide existing input defenses, but validation is not uniform across endpoints.
- Audit writes exist for selected actions. OWASP threat modeling, request limits, secure headers, centralized rate limiting, complete denial handling, and security regression coverage remain unfinished.

The frontend does not implement a complete OIDC login/callback/refresh/logout flow. Anonymous and expired sessions now navigate to an unguarded `/access-required` page that explicitly states sign-in is not integrated; role checks revalidate expired sessions. Demo mode must never be exposed as a secured deployment. Existing development credential defaults require removal/hardening; do not use them in a deployment or add secrets to Git.

See [authentication/RBAC](docs/security/authentication-rbac.md) and [audit governance](docs/security/audit-governance.md). These foundations are not a security certification.

## AI Security

| Threat/control area | Current position | Required control |
| --- | --- | --- |
| Direct/indirect prompt injection | Grounding instructions only | Treat retrieved text as data; separate instructions, limit tools and test adversarial inputs |
| RAG poisoning | Trusted-directory checks | Source approval, document version/provenance, ingestion permissions and poisoning tests |
| Sensitive-data leakage | Some role/tenant checks; bounded audit notes | Field minimization, source authorization, output checks and tenant-safe caching |
| Excessive agency/insecure tool use | Limited read-oriented agent tool set | Tool-specific authorization, execution budgets and no model-driven destructive execution |
| MCP authorization | Incomplete identity propagation | Authenticate callers, propagate trusted context, enforce tool policies and audit calls |
| Output validation | Answers returned as text/JSON contracts | Validate structured outputs; never execute generated text as code/SQL/commands |
| Human review | Disclaimers and limitations | Persist review, override and approval decisions for consequential workflows |
| Governance | Selected model/source metadata | Trace model/prompt version, evidence, user, tools, outcomes and review without storing sensitive raw prompts |

These controls align with OWASP LLM/GenAI themes including prompt injection, sensitive-information disclosure, improper output handling, and excessive agency. They are a control backlog, not a claim of complete OWASP coverage or jailbreak prevention.

## Data Architecture

- **PostgreSQL:** `employee`, `rag_documents`, `audit_events`, `outbox_events`, and `notifications` are the current business tables. JPA handles entities; JDBC handles vector queries and notification cursor/ingestion operations. Connection pooling is supplied through the Spring data stack.
- **Flyway:** V1 enables pgvector; V2 creates employee/document tables; V3 adds audit events; V4 adds tenant columns/indexes and tenant-aware employee-number uniqueness; V5 adds the transactional outbox; V6 adds tenant/recipient/source-event-scoped notifications and cursor indexes; V7 adds reports. Previously applied migrations must remain immutable. Hibernate is configured to validate, not automatically update, the schema.
- **pgvector:** document embeddings use the existing 768-dimensional schema. Changing the embedding model requires a dimension/provenance check and controlled re-embedding.
- **Redis — IN PROGRESS:** an opt-in Redis cache is available for the dashboard read model with 30-second TTLs, tenant-qualified keys, JSON serialization, and employee mutation eviction. Enable it only with `CACHE_REDIS_ENABLED=true` and `SPRING_CACHE_TYPE=redis`; sensitive AI responses are not cached.
- **Kafka — IN PROGRESS:** opt-in event transport, not the transactional source of truth. The outbox publisher uses `KAFKA_BOOTSTRAP_SERVERS`, `OUTBOX_KAFKA_TOPIC`, and bounded retry/ack settings. Notification consumer retries, contract validation, deduplication, and configurable `.DLT` routing exist; broker deployment, replay operations, and live DLQ verification are still required.

Employee history, optimistic locking, database-side dashboard aggregation, data retention and comprehensive isolation tests remain outstanding. Fresh migrations and a V3-to-V4 upgrade with employee/document/audit fixtures are tested. Legacy rows backfill into `demo`; deployment owners must review that mapping and the actual schema/history before applying it to existing records. Tests create UUID-named schemas and clean up only their own fixtures, leaving existing employee data untouched.

## Real-Time Architecture

**IN PROGRESS.** An approved versioned event can flow through Kafka to an authorized notification consumer, persist under tenant/recipient/source-event uniqueness, and be delivered through bounded SSE polling with individual event IDs and `Last-Event-ID` reconnect support. Authorization scopes reads and subscriptions to the authenticated tenant and subject; raw employee data is not broadcast. The Angular notification screen, compact header panel, read-state actions, and reconnecting SSE client are delivered. Real risk, prediction, and report event producers remain unfinished.

## Observability

**IN PROGRESS:** Spring Boot Actuator health/info/metrics/Prometheus endpoints are available on the separate management port (8081 by default), with liveness independent of optional AI services and readiness including the database health contributor. Flyway remains a startup migration/validation gate. Requests receive a bounded `X-Correlation-Id` that is also available to audit persistence through MDC. **PLANNED:** Grafana, distributed tracing and broader model/RAG telemetry.

The intended telemetry covers HTTP/database latency, error rates, pool pressure, JVM metrics, model/RAG/LLM/MCP latency, retrieval scores, and eventually cache behavior and Kafka lag. Model/prompt versions and token counts should be captured where available, without raw sensitive prompts or high-cardinality employee labels. Existing audit correlation IDs are not equivalent to end-to-end request tracing.

## Resilience

| Concern | Current state | Next control |
| --- | --- | --- |
| MCP outbound timeout | Explicit per-request timeouts | Error translation and caller identity propagation |
| ML proxy/LLM dependencies | Calls exist; isolation policies incomplete | Bounded connect/read timeouts and circuit breakers |
| Missing salary/performance artifact | Controlled unavailable response | Readiness checks and version compatibility validation |
| Missing attrition artifact | Can fail FastAPI startup | Controlled initialization/readiness |
| Audit storage failure | Logged and swallowed | Failure metrics and a durable delivery strategy |
| Retries/fallback | No comprehensive policy | Retry only appropriate failures; never fabricate predictions |
| Idempotency/DLQ | Not implemented | Idempotency keys, outbox and controlled replay for future async flows |
| Health | Basic backend/ML endpoints | Distinct liveness/readiness and dependency-aware readiness |

Core employee operations should remain available when optional AI services fail; this desired behavior requires integration tests and is not fully established today.

## Testing

| Layer | Existing evidence | Gap |
| --- | --- | --- |
| Java | JUnit/Mockito plus PostgreSQL/Flyway notification, migration, tenant-isolation, SSE cursor and HTTP authorization tests | Real external OIDC validation, complete API authorization matrix and broker/DLQ integration |
| Python | Pytest prediction/API tests under `ml-service/tests/` | Current full rerun, promotion contract, artifact parity, feature leakage/fairness review |
| Angular | Vitest component/service and real-router secure/demo navigation tests | Interceptor/visibility coverage and browser E2E |
| Infrastructure | Docker/Compose definitions and rendered Kubernetes baseline | Testcontainers PostgreSQL/pgvector, Kafka/Redis integration tests and runtime deployment verification |
| AI/MCP | Tool/retrieval code and manual client scripts | Automated injection, retrieval quality, tool authorization and multi-step agent tests |

Latest local evidence (12 October 2026): backend **76 tests passed**, including application-context startup after Flyway V6, migration upgrade coverage, notification contract/consumer tests, PostgreSQL tenant/recipient isolation, duplicate ingestion, rollback visibility, SSE cursor replay and connection-boundary tests. The integration test requires reachable PostgreSQL/pgvector and creates isolated schemas; it mocks chat/agent and OIDC boundaries and is not a live Ollama/Kafka smoke test. ML **106 tests passed** with one pytest-asyncio deprecation warning. Frontend **49 tests across 20 files passed** and its production build completed after data-dependent routes were changed to request-time SSR rather than build-time prerendering. Compose configuration validation and Kubernetes manifest rendering passed; Docker image build/runtime health and cluster rollout were not verified. No CI badge, coverage percentage, or passing E2E claim is provided.

Commands from the respective project folders:

```powershell
# backend/spring-boot-app
.\mvnw.cmd test
# ml-service (use its Python environment)
python -m pytest
# frontend
npx ng test --watch=false
npm run build
```

## DevSecOps

**IN PROGRESS — partial CI/security workflows exist; this is not yet a release/deployment pipeline.**

```mermaid
flowchart LR
    G[GitHub] --> B[Build]
    B --> T[Tests and coverage]
    T --> Q[SonarQube]
    Q --> S[SAST]
    S --> C[SCA]
    C --> K[Secret scan]
    K --> I[Container scan]
    I --> IT[Integration tests]
    IT --> D[DAST against ephemeral deployment]
    D --> A[Approved deployment]
```

Scanning must not print credentials or private payloads. Dependency findings need triage, pinned/reproducible inputs, and an exception process. Deployment requires explicit credentials and approvals; a successful build is not evidence of a secure release.

## Frontend

Angular is the primary UI, with routed dashboard, employee directory/form/profile, prediction screens, risk intelligence, HR assistant, and audit pages. Search, pagination, data display, selected loading/error states and an unguarded access-required page are implemented. Data-dependent routes use request-time SSR rather than build-time prerendering so production builds do not require a live backend. Secure/demo navigation has router tests; provider login integration remains unfinished.

The target enterprise experience adds workforce analytics, document/knowledge administration, reports, notifications, AI operations, system health, and administration screens. A consistent sidebar/top-bar layout, dark/light theme, accessible dialogs, skeletons, confirmation flows and responsive states need systematic completion and visual verification. Data-dependent routes now use request-time SSR instead of build-time prerendering so frontend builds do not require a live backend.

Screenshot capture is pending. No placeholder screenshot is presented as a working screen.

## Project Structure

Source/documentation layout; generated caches, environments and build output are omitted:

```text
backend/spring-boot-app/
  src/main/java/com/employeeintelligence/
    api/                     # Controllers, configuration, agent, API DTOs/errors
    dto/ mapper/ model/ repository/ security/ service/
  src/main/resources/
    db/migration/            # V1 through V6
    application.properties
    application-local.properties
    application-secure.properties
  src/test/java/
  pom.xml
  Dockerfile
frontend/
  src/app/
    components/ config/ guards/ interceptors/ models/ services/
  public/
  angular.json
  package.json
ml-service/
  data/raw/employee_data.csv
  models/                    # Four JSON-only model/rule artifacts, metadata included
  notebooks/
  src/                       # FastAPI, model code and explicit training commands
  tests/
  app.py                     # Legacy Streamlit UI
  Dockerfile
mcp-server/
  server.py
  requirements.txt
  test_client.py
  test_http_client.py
documents/hr-policies/
docs/
  ai/
  ml/
  notifications/              # Versioned event envelope and producer boundary
  security/
  decisions/
Dockerfile                   # Older root ML packaging definition
docker-compose.yml
README.md
```

Some Java source directories and declared `com.employeeintelligence.api.*` packages are not aligned; namespace cleanup is a separate refactor, not a reason to rebuild the application.

## API Documentation

Spring is the application-facing API. FastAPI is an internal inference boundary and should not be exposed publicly without explicit controls. Secure-mode examples require a verified token with the appropriate roles and tenant claim; no credentials are included below.

| Method | Spring endpoint | Purpose |
| --- | --- | --- |
| GET / POST | `/api/employees` | List/create employees; prefer bounded search for reads |
| GET / PUT / DELETE | `/api/employees/{id}` | Detail/update/delete |
| GET | `/api/employees/search?query=...&department=...&page=0&size=20&sortBy=name&sortDirection=ASC` | Paged directory |
| GET | `/api/dashboard/summary` | Workforce summary |
| GET / POST | `/api/notifications`, `/api/notifications/{id}/read` | Tenant/subject-scoped notification list and read state |
| GET | `/api/notifications/stream` | Bounded SSE stream with `Last-Event-ID` reconnect cursor |
| POST | `/api/ml/predict` | Attrition proxy |
| POST | `/api/ml/predict/salary` | Salary proxy |
| POST | `/api/ml/predict/performance` | Performance proxy |
| POST | `/api/ml/predict/promotion` | Promotion-readiness proxy; requires `PerformanceRating` |
| GET | `/api/ml/models` | Static model registry |
| GET | `/api/ai/employees/{id}/risk` | Employee attrition assessment |
| GET | `/api/ai/employees/{id}/risk-summary` | Composite risk; live multi-service flow still needs verification |
| POST | `/api/rag/ingestion?filePath=...&source=...` | Ingest an existing trusted-directory file; not multipart upload |
| POST / GET | `/api/rag/documents`, `/api/rag/documents/search` | Document insertion/vector search |
| POST | `/api/rag/ask` | Grounded HR question; blank or over-2000-character questions are rejected |
| POST | `/api/agent/ask` | Tool-using agent question |
| POST | `/api/ai/chat` | General AI chat path; blank or over-2000-character messages are rejected |
| GET | `/api/audit/events` | Filtered/paged audit reads |
| GET | `/api/health` | Basic health response |

### Paged directory example

```http
GET /api/employees/search?page=0&size=20&sortBy=name&sortDirection=ASC
```

Example response for an empty result, not measured workforce data:

```json
{"content": [], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0}
```

### Salary example

`POST /api/ml/predict/salary` (or `/predict/salary` directly on a local FastAPI process):

```json
{
  "Age": 30,
  "Department": "Research & Development",
  "JobLevel": 2,
  "JobRole": "Research Scientist",
  "TotalWorkingYears": 8,
  "YearsAtCompany": 4,
  "Education": 3,
  "PercentSalaryHike": 14,
  "PerformanceRating": 3,
  "Gender": "Female",
  "MaritalStatus": "Single",
  "OverTime": "No",
  "StockOptionLevel": 1
}
```

Illustrative response shape; `5000.00` is not an asserted output for that request:

```json
{
  "estimated_monthly_income": 5000.00,
  "model_version": "salary-regression-v2",
  "algorithm": "random-forest-regressor"
}
```

The current salary request still requires compatibility fields `Gender` and `MaritalStatus`, although the trainer ignores them. This is a contract-cleanup item. Dataset income units are not a verified currency.

### RAG and agent examples

```http
POST /api/rag/ask
Content-Type: application/json

{"question": "What does the available overtime policy say?"}
```

Illustrative RAG contract, not a recorded LLM result:

```json
{
  "question": "What does the available overtime policy say?",
  "answer": "The available HR documents do not contain enough information to answer this question.",
  "sources": []
}
```

Sources, when present, contain `source`, `similarity`, and `content`. `POST /api/agent/ask` accepts the same `question` field and returns `question` and `answer`; it does not yet return a complete tool trace.

FastAPI normally exposes `/docs` when startup succeeds. Springdoc is declared for `/v3/api-docs` and Swagger UI, but compatibility with the current Spring Boot major version remains unverified. The repository does not yet supply a validated, versioned cross-service API specification.

## Local Development

### Prerequisites and readiness gates

| Dependency | Baseline |
| --- | --- |
| Java | JDK 21 for the Maven target and container; earlier local checks used JDK 24, so standardize CI on 21 |
| Python | 3.12, matching the ML container; use separate ML/MCP virtual environments |
| Node | Angular 21-compatible Node, recommended 22.12+ in the 22.x line or compatible newer LTS |
| npm | `package.json` declares 11.15.0; use the committed lockfile |
| Database | PostgreSQL 17 with pgvector and a dedicated development database |
| AI runtime | Ollama with `llama3.2` and `nomic-embed-text`, for AI flows only |
| Containers | Docker Engine/Desktop and Compose v2, if using the local database container |
| Kafka | Optional single-node KRaft Compose profile for development; publisher and notification consumer require explicit configuration and are not part of the default startup |
| Redis | Dashboard cache is opt-in; Redis is not part of the default Compose stack |

**Known gate:** do not treat these commands as a verified full-stack quickstart. Flyway startup wiring, V1–V7 and a V3-to-V7 fixture upgrade pass integration tests in isolated schemas. The configured local PostgreSQL database was last verified at schema version 6; V7 has not been applied to that existing database. Before migrating it or another deployment, back up the database and inspect its actual schema and Flyway history, especially if tables were previously created outside Flyway. The local startup check does not certify other databases. Do not work around mismatches with `ddl-auto=update`, disabled validation, an arbitrary baseline, or edits to applied migrations.

Use one canonical checkout of this repository. Do not mirror `.git`, `.venv`, `node_modules`, secrets or database volumes between copies. The following commands assume a terminal at the repository root unless a working folder is specified; run long-lived processes in separate terminals.

### Startup order

1. PostgreSQL/pgvector and reviewed migrations.
2. FastAPI with compatible existing artifacts; Ollama if demonstrating AI.
3. Spring Boot with explicit database configuration.
4. Angular.
5. Optional MCP after its SDK/runtime and authorization path are verified.

### Database

Provide `POSTGRES_DB`, `POSTGRES_USER` and `POSTGRES_PASSWORD` through a private local environment or ignored Compose `.env`. `POSTGRES_PASSWORD` is required by Compose; no committed database password fallback is provided. Never use local demo configuration for a deployment.

```powershell
# Set the password in the current shell, or create an ignored root .env file.
$env:POSTGRES_PASSWORD = '<inject-privately>'
$env:SPRING_PROFILES_ACTIVE = 'local'
docker compose up -d postgres
```

Compose publishes database, ML, API and management ports on loopback only. Select `local` explicitly for a local/demo setup; it permits unauthenticated requests and must never be used for a deployment. Packaged Spring applications default to fail-closed `secure`; the Maven `spring-boot:run` goal selects `local` for developer convenience. Secure mode requires an approved OIDC issuer. Do not expose local demo services beyond a trusted machine. This uses the configured PostgreSQL port; avoid a conflict with an existing local PostgreSQL server. Do not delete an existing volume to resolve a migration problem.

### Python inference — working folder `ml-service/`

```powershell
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe -m uvicorn src.api:app --host 127.0.0.1 --port 8000
```

On POSIX, use `python3.12 -m venv .venv` and `.venv/bin/python`. Start with the existing model artifacts; do not retrain on every startup. Only when deliberately regenerating artifacts:

```powershell
.\.venv\Scripts\python.exe -m src.train_salary_model
.\.venv\Scripts\python.exe -m src.train_performance_model
```

These commands write one complete JSON artifact each, with metadata included. Attrition uses the converted existing trained weights; training/evaluation notebooks remain under `ml-service/notebooks/`. There is no equivalent production training lifecycle for all models. Promotion's JSON is an honest rule configuration, not fabricated promotion training data.

### Ollama — separate terminal

```powershell
ollama pull llama3.2
ollama pull nomic-embed-text
ollama serve
```

Use the existing Ollama service if it is already running rather than starting a second server. Model downloads require network access and sufficient local resources.

### Spring Boot — working folder `backend/spring-boot-app/`

When launched from this folder, Spring Boot imports the ignored root `.env` file for local settings such as `POSTGRES_PASSWORD`. Explicit `SPRING_DATASOURCE_*` environment variables override it. The Maven `spring-boot:run` goal selects the `local` profile by default so a fresh developer launch does not require an OIDC issuer. This applies only to Maven's run goal; packaged applications continue to default to the fail-closed `secure` profile. For a deployment, inject credentials through the deployment secret manager rather than relying on a local `.env` file.

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5432/employee_intelligence'
$env:RAG_INGESTION_DIRECTORY = (Resolve-Path '..\..\documents').Path
.\mvnw.cmd spring-boot:run
```

For secure-mode Maven startup, provide the approved issuer and override the run-goal profile explicitly:

```powershell
$env:SECURITY_OAUTH2_ISSUER_URI = 'https://<approved-issuer>'
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=secure'
```

POSIX uses `./mvnw spring-boot:run` and equivalent environment exports. CSV import is disabled by default. Enable it only after reviewing import behavior and confirming the target database; the existing dataset is `../../ml-service/data/raw/employee_data.csv` relative to this working folder.

For secure-mode backend testing, select `SPRING_PROFILES_ACTIVE=secure` and set `SECURITY_OAUTH2_ISSUER_URI` to an approved issuer. Tokens need a supported role and tenant claim. This does not create an identity provider or complete the frontend login flow.

### Angular — working folder `frontend/`

```powershell
npm ci
npm start
```

Development UI: `http://localhost:4200`; API default: `http://localhost:8080/api`. Runtime configuration reads `window.__APP_CONFIG__` before application initialization, but automatic deployment-time injection is unfinished. Employee/workforce routes render client-side because their live API data requires browser runtime configuration and authorization; do not prerender employee records into static output.

### Optional MCP — working folder `mcp-server/`

```powershell
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe server.py
```

The host process binds to `127.0.0.1:8001` by default. To run it with the local Compose stack, use `docker compose --profile mcp up --build`; `MCP_ROLE=employee` exposes policy search only. Set a more privileged capability filter only for a trusted local demo. The adapter is not caller authentication or an authorization bypass; do not expose it publicly.

## Environment Variables

| Variable / config key | Purpose | Notes |
| --- | --- | --- |
| `SERVER_PORT` | Spring HTTP port | Default 8080 |
| `MANAGEMENT_SERVER_PORT` | Spring Actuator management port | Default 8081; expose only to the monitoring/network boundary |
| `SPRING_PROFILES_ACTIVE` | `local` or `secure` | Packaged default is fail-closed `secure`; Maven `spring-boot:run` defaults to `local`; Compose requires explicit selection |
| `SPRING_DATASOURCE_URL` | JDBC connection URL | Supply per environment |
| `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | Database identity | Inject privately; never commit |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | Hibernate schema policy | Keep `validate` for the intended deployment |
| `SPRING_JPA_SHOW_SQL` | SQL logging | Avoid sensitive-data exposure |
| `SPRING_FLYWAY_BASELINE_ON_MIGRATE` | Existing-schema baseline behavior | Defaults to `false`; only enable after reviewing the existing schema and Flyway history; not a substitute for schema validation |
| `ML_SERVICE_URL` | Spring-to-FastAPI address | Local default `http://127.0.0.1:8000` |
| `CORS_ALLOWED_ORIGINS` | Browser origins allowed by Spring Boot | Comma-separated exact origins; local defaults are `http://localhost:4200,http://127.0.0.1:4200` |
| `ML_CORS_ALLOWED_ORIGINS` | Browser origins allowed by FastAPI | Comma-separated exact origins; same local defaults; wildcard origins are rejected |
| `LANGCHAIN4J_HTTP_CLIENT_BUILDER_FACTORY` | LangChain4j HTTP implementation | Defaults to `dev.langchain4j.http.client.jdk.JdkHttpClientBuilderFactory` to avoid ambiguous classpath discovery |
| `SPRING_DATASOURCE_PASSWORD` | Spring Boot database password | Required; no source-controlled default |
| `EMPLOYEE_IMPORT_ENABLED`, `EMPLOYEE_IMPORT_FILE` | Explicit CSV startup import | Default disabled; do not blindly reimport existing records |
| `RAG_INGESTION_DIRECTORY` | Trusted ingestion root | Configure explicitly for the working folder/container |
| `RAG_INGESTION_MAX_FILE_SIZE_BYTES` | File size limit | Default 10485760 |
| `RAG_INGESTION_ALLOWED_EXTENSIONS` | Allowed input extensions | Default `txt,md,csv,json` |
| `OLLAMA_BASE_URL` | Chat/embedding runtime | Local default `http://localhost:11434` |
| `OLLAMA_CHAT_MODEL`, `OLLAMA_EMBEDDING_MODEL` | Model identifiers | Defaults above; embedding dimensions must match storage |
| `OLLAMA_CHAT_TEMPERATURE` | Chat sampling setting | Default 0.7 |
| `SECURITY_OAUTH2_ISSUER_URI` | JWT issuer in secure profile | Public issuer URL, never an access token |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Compose database configuration | Supply private environment values; `.env.example` contains placeholders only |
| `POSTGRES_PORT`, `ML_SERVICE_PORT`, `BACKEND_PORT`, `KAFKA_PORT` | Compose host ports | Avoid exposing internal services unnecessarily; Kafka is profile-gated |
| `BACKEND_MANAGEMENT_PORT` | Compose host port for Actuator | Default 8081; keep restricted to health/monitoring consumers |
| `KAFKA_BOOTSTRAP_SERVERS`, `OUTBOX_PUBLISHER_ENABLED`, `OUTBOX_KAFKA_TOPIC` | Optional outbox publisher | Publisher remains disabled by default; broker profile must be running before enabling |
| `OLLAMA_BASE_URL` | Chat/embedding runtime | Host-installed or optional Compose `ai` profile; model downloads are manual |
| `window.__APP_CONFIG__` | Browser `apiBaseUrl`, `mlApiBaseUrl`, `authEnabled`, `oidcAuthority`, `oidcClientId` | Public configuration, not a secret store or completed OIDC client; local ML default is `http://127.0.0.1:8000` |

Spring Boot loads the ignored root `.env` when started from `backend/spring-boot-app/`; Compose also reads it. Python does not load it. Configure Python process settings explicitly. Kafka publisher and Redis cache settings are opt-in; only Kafka's development broker is included under the `messaging` Compose profile. `.env` is ignored; never copy real values into `.env.example`.

## Docker

The default Compose stack defines PostgreSQL/pgvector, FastAPI, and Spring Boot. Kafka and Ollama are optional `messaging` and `ai` profiles; neither downloads models or enables event publishing automatically. Angular, MCP and Redis are not Compose services.

```powershell
# Root; Compose requires an explicit profile and private DB password.
$env:SPRING_PROFILES_ACTIVE = 'local'
$env:POSTGRES_PASSWORD = '<inject-privately>'
docker compose up --build
```

The backend Dockerfile uses a Java 21 multi-stage build and non-root runtime. The ML image uses Python 3.12 slim and a non-root `appuser`; Compose uses `ml-service/Dockerfile`.

The backend Compose probe uses `/actuator/health/readiness` with a bounded `curl` request; the ML probe uses `/ready`. Use `local` only for trusted demos and `secure` with an approved issuer for deployment. `docker compose config --quiet` validates configuration only; it is not a passing deployment test. Do not publish `docker compose config` output when it contains resolved secrets.

## Kubernetes

**PLANNED.** No ready-to-apply Kubernetes deployment is claimed. The intended production packaging includes Deployments, Services, public ConfigMaps, externally supplied Secrets, resource requests/limits, non-root security contexts, and separate readiness/liveness probes. Horizontal scaling must account for database connections and inference memory. Local development does not require a cluster.

## CI/CD

**IN PROGRESS.** A checked-in GitHub Actions CI workflow now runs backend tests with PostgreSQL/pgvector, ML tests plus JSON-only artifact enforcement, frontend tests/build, and Docker Compose configuration validation. It is a quality gate, not yet a release/deployment pipeline.

Workflow: [`.github/workflows/ci.yml`](.github/workflows/ci.yml). It does not claim SonarQube, SAST, SCA, DAST, container scanning, deployment, or coverage enforcement; those remain planned additions.

The repository now includes `.github/workflows/security.yml` with CodeQL for Java/TypeScript/Python, Gitleaks secret scanning, Python `pip-audit`, npm audit, and Trivy configuration scanning. These jobs run on pushes/PRs and weekly, but their results depend on GitHub Actions execution and dependency advisories; no passing run is claimed from this local session.

Target quality gates: practical module-level coverage toward 80%, no leaked secrets, and no unreviewed critical dependency, SAST, or container findings. These are goals, not measured results. DAST and built-image scanning still require an authorized disposable deployment/runner. Production deployment and cloud credentials require explicit setup and approval.

## Security Testing

Existing HTTP tests exercise selected HR allow/deny cases using mocked JWT authorities; they do not verify real issuer signature validation. Expand testing to anonymous/expired/wrong-issuer/wrong-audience tokens, missing tenant claims, cross-tenant IDOR, mutation denial, CORS and request-size behavior.

AI/security tests should include unauthorized MCP tools, malicious retrieved instructions, source permission boundaries, sensitive-field leakage, hostile file paths, poisoned documents, output-schema violations and tool-call budgets. Validate controls with deterministic assertions where possible; a model refusing one adversarial prompt is not proof of robust protection. Document threats and mitigations using STRIDE and OWASP API/LLM concepts.

## AI Governance

Current model metadata, source responses, risk limitations, and selected audit records support a foundation for explainability. The registry is not an approval workflow and the risk score is not validated ground truth.

The next governance boundary records model/prompt version, data/document provenance, timestamp, authorized user, tool execution, and review outcome. Human review, override decisions, retention and restricted exports require actual persistence and authorization—not only UI disclaimers. Minimize PII in telemetry and never store tokens, credentials, or unnecessary raw prompts in audit logs.

## Architecture Decisions

- [ADR 0001 — Evolve the existing platform incrementally](docs/decisions/0001-evolve-existing-platform.md): preserve the current stack and data, retain deployment boundaries until extraction is justified, and distinguish architecture intent from operational evidence.
- Supporting design notes: [risk engine](docs/ai/risk-engine.md), [authentication/RBAC](docs/security/authentication-rbac.md), [audit governance](docs/security/audit-governance.md), and the model reports linked above.

Future ADRs should record concrete decisions about event delivery, artifact format, identity integration and retrieval design when those changes are approved. No completed ADR is implied for an undecided technology.

## Trade-offs

| Decision | Rationale and cost |
| --- | --- |
| REST now; GraphQL later | Resource APIs are already established. Dashboard aggregation may justify GraphQL, but schema authorization/query cost must be controlled |
| REST now; selective gRPC later | FastAPI HTTP is easy to inspect and integrate. Introduce protobuf/gRPC only for a measured internal contract/latency benefit |
| Kafka versus synchronous calls | Events decouple background consumers but introduce delivery, ordering and replay complexity. Interactive reads should not become queued workflows |
| Shared PostgreSQL today | Simple transactions and operations suit current scope; enforce logical ownership before considering independent service databases |
| pgvector versus a vector-only store | Existing SQL, tenant predicates and operational familiarity reduce infrastructure; benchmark retrieval/index needs before adding another database |
| Redis caching | Can reduce repeated work but creates invalidation, authorization and stale-data risks; do not add it before a legitimate access pattern is established |
| MCP | A reusable tool interface, not a substitute for backend authentication or a requirement for every internal call |
| Local Ollama | Useful local control and experimentation, but memory, latency, model compatibility and availability remain operational responsibilities |
| JSON versus pickle models | Validated data-only preprocessing/parameter JSON removes runtime pickle loading; limited supported estimators and parity tests are the maintenance cost |
| Modular monolith versus microservices | Current scope benefits from simpler delivery. Extract only when domain ownership, isolation or independent scaling justifies the added failure modes |

## Scalability

Horizontal Spring/FastAPI replicas are a target, not a tested capacity claim. First bound list endpoints, move dashboard aggregation to SQL, inspect query plans, cap connection pools, and benchmark tenant-aware indexes. Model processes multiply artifact memory; configure worker counts against measured CPU/RAM rather than request volume alone.

Future report/ingestion workers can scale independently. Kafka partitions bound consumer parallelism; Redis must preserve access boundaries. LLM concurrency needs admission control and timeouts. At millions of employee records, retention, query shape, tenancy strategy, partitioning and actual workload matter more than adding services. No million-employee benchmark has been performed.

Cloud mapping is possible without making it mandatory: AWS ECS/EKS for processes, RDS PostgreSQL with supported pgvector, ElastiCache for future Redis, MSK for future Kafka, S3 for governed documents/artifacts, and IAM/Secrets Manager/CloudWatch for deployment controls. Equivalent managed services on Azure/GCP are architectural alternatives. None is an existing deployment claim.

## Reliability

| Failure | Current exposure | Recovery direction |
| --- | --- | --- |
| Database/schema unavailable | Backend startup or persistence fails | Restore connectivity; validate reviewed migrations against backups/disposable schemas; never disable validation to hide drift |
| ML unavailable | Intelligence calls fail | Return clear unavailable states while retaining core employee access; add bounded timeouts and isolation tests |
| Corrupt model artifact | Attrition may fail startup; other loaders reject incompatible files | Deploy a validated known-compatible artifact; add readiness and rollback controls |
| Ollama unavailable | Chat, embeddings and agent features unavailable | Surface an explicit dependency error; do not substitute invented answers |
| Audit persistence failure | Primary operation continues, audit may be lost | Monitor loss and design durable delivery with documented compliance trade-offs |
| Kafka outage | Publisher is disabled by default; optional broker can be unavailable | Outbox rows remain for retry; production alerting, consumer recovery, and replay procedures are not implemented |
| Future Redis outage | Not applicable yet | Define whether a cache fails open to the database or a security limiter fails closed |

Backups, restore drills, SLOs, alerting, and disaster-recovery procedures remain to be implemented and tested.

## Limitations

1. **Deployment startup is not fully verified:** isolated-schema application startup and upgrades pass, but the pre-existing local database was not migrated and the full live service stack remains unverified.
2. **Composite risk requires live verification:** the promotion request-contract defect is repaired, but backend/FastAPI/Angular integration still requires an end-to-end exercise.
3. **Promotion is not learned ML:** the existing dataset has no historical promotion outcome. Do not infer one from tenure and report it as truth.
4. **Security is incomplete:** local mode is permit-all and OIDC login is unfinished. The frontend redirect loop is repaired; complete tenant/role enforcement has not been proven end to end.
5. **Model registry is static:** it omits salary and does not implement deployment approvals, rollback or monitoring.
6. **Model limitations:** synthetic data, potential feature-timing leakage, bias/proxy risks, uncalibrated scores, and no external validity guarantee. Artifact metadata is not a substitute for validation.
7. **RAG/agent/MCP integration remains partial:** no complete prompt-injection defense, retrieval evaluation, document versioning, tool identity propagation or full workflow trace.
8. **Deployment is unfinished:** the health-check path/tooling is corrected in configuration; development credential fallbacks, incomplete container hardening and no verified complete Compose stack remain. Kubernetes actuator probes now target the separate management port, but cluster rollout is unverified.
9. **Advanced platform capabilities remain partial or planned:** Kafka broker/DLQ operations, GraphQL, gRPC, reports, telemetry dashboards and release security gates remain incomplete. The outbox, notification contract, consumer deduplication and SSE backend foundation exist.
10. **Testing is not comprehensive:** no demonstrated E2E/Testcontainers suite or measured 80% coverage. Historical passing tests do not override current defects.

## Implementation Status

| Feature | Status |
| --- | --- |
| Employee CRUD/search/filter/page/sort logic and tests | IMPLEMENTED |
| Angular directory and application shell | IMPLEMENTED |
| Employee 360 history/timeline/audit completion | IN PROGRESS |
| Dashboard summary and complete workforce analytics | IN PROGRESS |
| Existing attrition inference | IMPLEMENTED |
| Experimental salary training/serving | IMPLEMENTED |
| Performance modeling and leakage review | IN PROGRESS |
| Promotion endpoint and honest target definition | IN PROGRESS |
| JSON-only complete model/rule artifacts | IMPLEMENTED |
| JSON-backed model registry and composite risk engine | IN PROGRESS |
| Flyway wiring, fresh schema and V3-to-V4 fixture migration | IMPLEMENTED |
| Existing deployment database migration/backup verification | IN PROGRESS |
| JWT/RBAC and complete identity flow | IN PROGRESS |
| Tenant isolation evidence across persistence paths | IN PROGRESS |
| Audit and AI governance | IN PROGRESS |
| RAG/knowledge platform | IN PROGRESS |
| Hybrid retrieval and retrieval evaluation | PLANNED |
| Tool-using agent and secure MCP integration | IN PROGRESS |
| Redis cache/rate limiting | PLANNED |
| Audit outbox and opt-in Kafka publisher | IN PROGRESS |
| Versioned Kafka notification contract, consumer deduplication, bounded retries and DLQ routing | IN PROGRESS |
| Kafka broker operations, replay and end-to-end event producers | PLANNED |
| Reports and human-review workflow | IN PROGRESS |
| Notification persistence, contract, consumer deduplication and SSE cursor backend | IN PROGRESS |
| Angular notification UI | IMPLEMENTED |
| Real risk, prediction, and report notification producers | PLANNED |
| Complete enterprise UI / theme / accessibility verification | IN PROGRESS |
| GraphQL / justified internal gRPC | PLANNED |
| Comprehensive resilience and telemetry | PLANNED |
| Unit tests and selected API tests | IMPLEMENTED |
| Database/security/E2E test coverage | IN PROGRESS |
| Testcontainers suites | PLANNED |
| DevSecOps CI and security scanning workflows | IN PROGRESS |
| Release/deployment security pipeline | IN PROGRESS |
| Full Docker deployment | IN PROGRESS |
| Kubernetes manifests/rendering and management-port probes | IN PROGRESS |
| Architecture/security/interview documentation | IN PROGRESS |

## Architecture and setup documentation

The current system and proposed boundaries are described in [system architecture](docs/architecture/system-architecture.md), [service boundaries](docs/architecture/service-boundaries.md), [employee lifecycle](docs/architecture/employee-lifecycle.md), and [role access matrix](docs/architecture/role-access-matrix.md). Setup and operational references: [Windows development](docs/setup/windows-development.md), [environment variables](docs/setup/environment-variables.md), [database ownership](docs/database/data-ownership.md), [API overview](docs/api-contracts/api-overview.md), [Kafka events](docs/event-contracts/kafka-events.md), [local AI/RAG/MCP](docs/ai-rag-mcp/local-ai-setup.md), [testing strategy](docs/testing/testing-strategy.md), and [implementation phases](docs/implementation-roadmap/implementation-phases.md). Each document distinguishes existing implementation from planned work.

### Documentation maintenance contract

Each capability change must update its row, affected API/setup/environment sections, limitations and verification evidence in the same change. Promote a row to IMPLEMENTED only after the scoped behavior and relevant failure paths are verified. Distinguish source inspection, unit tests, integration tests and live demonstrations. Do not add passing badges, coverage numbers, screenshots or deployment claims without evidence. This is a review discipline, not an unattended documentation automation.

## Demo Flow

**Eight-to-ten-minute interview route, after preflight.** Confirm backend migration/startup, seeded existing data, FastAPI artifact loading, Angular access, and any optional Ollama/MCP dependencies. If preflight fails, present the limitation and architecture instead of simulating a successful response. Use an employee ID actually returned by the directory, not a presumed ID.

| Time | Demonstration | Honest boundary |
| --- | --- | --- |
| 0:00–1:00 | Explain fictional Nexora and show the current architecture | Call out local/demo mode; do not demonstrate a nonexistent login flow |
| 1:00–2:15 | Search/filter/page employees and inspect the dashboard | Values must come from the existing dataset, not decorative statistics |
| 2:15–3:15 | Open Employee 360 | Live risk summary and employee context are verified; audit timeline breadth remains bounded |
| 3:15–4:15 | Request attrition and salary estimates | Discuss provenance, units, thresholds, uncertainty and human review |
| 4:15–5:00 | Explain performance and promotion/risk design | Live deterministic promotion/risk flows are available; promotion is not a learned outcome |
| 5:00–6:15 | Ask an HR policy question and inspect sources/scores | Verified through live Ollama/pgvector RAG; distinguish citation from answer correctness |
| 6:15–7:15 | Exercise an agent question or an MCP tool | Warm Ollama before the agent demo; MCP caller identity and public deployment remain out of scope |
| 7:15–8:15 | Inspect selected audit events and HTTP authorization tests | Explain incomplete correlation/coverage and mock-JWT scope |
| 8:15–10:00 | Discuss failures, trade-offs and the next phase | Real-time alerts, reports and observability dashboards are roadmap items, not live demonstrations |

## Interview Discussion Points

| Question | Engineering discussion |
| --- | --- |
| Why PostgreSQL? | Transactional consistency, relational workforce queries, tenant predicates and shared pgvector operations |
| Why Kafka? | Proposed decoupled notifications/analytics; contrast outbox and replay complexity with simple synchronous calls |
| Why Redis? | Justified caching/rate limiting, tenant-scoped keys, invalidation and outage behavior; not implemented yet |
| Why GraphQL? | Potential dashboard aggregation, schema authorization and query-cost controls; not a REST replacement |
| Why gRPC? | A measured internal contract/throughput use case would justify it; no need to replace existing HTTP indiscriminately |
| Why MCP? | A controlled tool boundary reusable by AI clients; identity propagation and least privilege remain essential |
| Why RAG and pgvector? | Ground responses in maintained policy evidence without duplicating database operations into another vector platform |
| How is the AI agent secured? | Backend authorization, scoped data access and non-destructive tools; distinguish existing controls from missing per-tool/identity tests |
| How do you prevent prompt injection? | Defense in depth, treating retrieved text as data, limiting agency and testing attacks; no perfect prevention claim |
| How do you scale prediction? | Stateless serving where possible, artifact versioning, worker memory limits, admission control and latency measurement |
| How do you handle Kafka failure? | Proposed durable outbox, retry classification, idempotent consumers, DLQ inspection/replay |
| How do you handle LLM failure? | Timeouts, clear unavailable states and core-service isolation; never invent a fallback policy answer |
| How is idempotency implemented? | It is planned: operation/event identifiers, transactional deduplication and replay tests must precede the claim |
| How is RBAC implemented? | Spring URL/method rules, issuer role mapping, backend authority and Angular UX checks; full JWT/OIDC integration remains |
| How do you monitor the system? | Current logs/basic health versus planned metrics/traces and privacy-preserving AI telemetry |
| How would you deploy to AWS? | Portable containers, managed PostgreSQL/pgvector, private networking, secrets and optional managed messaging/cache; no existing AWS deployment |
| How would you support millions of employees? | Bounded queries, indexes, aggregation, tenancy, measured partitioning, worker isolation and load tests before capacity claims |

## Future Evolution

1. **Complete live baseline verification:** migration wiring, promotion contract, nullable search and secure navigation have regression fixes; next validate the existing deployment database upgrade and full container/service flows without replacing data.
2. **Complete model contracts:** JSON consolidation and parity tests are implemented; validate feature timing and populate a truthful lightweight registry next. Keep promotion limitations explicit.
3. **Strengthen trusted access:** finish OIDC integration, prove tenant/role isolation and enforce MCP identity/tool policies.
4. **Deliver one meaningful asynchronous workflow:** approved event delivery and a notification/report path with retries, idempotency and operational evidence.
5. **Measure and release:** retrieval/AI security evaluation, dependency resilience, integration/E2E coverage and a minimal security-gated deployment pipeline.

Add infrastructure only when an approved capability needs it. Enterprise quality is demonstrated by correct behavior, clear boundaries, reliable operations and honest evidence—not by the number of technologies listed.
