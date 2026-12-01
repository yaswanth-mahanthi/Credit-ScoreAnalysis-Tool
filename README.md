# Creditwise — Credit Score Analysis

Creditwise is a portfolio application for exploring a Java microservice backend and an Angular dashboard. It provides an educational score estimate and practical improvement guidance; it is not a credit bureau, lending decision, or financial advice.

## Architecture

| Component | Location | Local URL / port | Responsibility |
|---|---|---|---|
| Angular dashboard | `angular-frontend/` | http://localhost:4200 | Registration, login, score simulator, history and service status |
| Cloud Gateway | `cloudgateway/cloudgateway/` | http://localhost:8080 | Routes `/users/**` and `/score/**` |
| User Management | `userms/userms/` | 8081 | Password hashing, registration, login and JWT issuance |
| Credit Scoring | `credit/credit/` | 8082 | User-owned scores, history, Redis cache and improvement insights |
| PostgreSQL / Redis / Kafka / Mailpit | `docker-compose.yml` | Mailpit UI: http://localhost:8025 | Local state, messaging, and email development services |

The services use Java 17, Spring Boot, and Maven. H2 is the default for running a service directly; Docker Compose uses PostgreSQL and persistent volumes. Spring Boot Actuator exposes health and readiness endpoints for orchestration.

## Authentication and API

Register with `POST /users/register` using JSON such as `{"username":"sam","email":"sam@example.com","password":"<your password>"}`. Registration always creates a `USER`; callers cannot select their own role. Log in with `POST /users/login` and the same JSON shape for username and password. The response includes an access token and a safe user summary. Tokens are signed with `JWT_SECRET`, expire after one hour, and carry the authenticated user ID and role.

The Angular HTTP interceptor adds the token as a bearer header. The gateway forwards requests and each service validates the signature. Credit operations use the user ID from the token rather than trusting an ID in the request, so one user's score routes cannot be used to access another user's data. `ADMIN` accounts are provisioned by a trusted operator; public registration cannot grant that role.

Useful routes through the gateway:

| Method and route | Purpose |
|---|---|
| `POST /users/register` | Create a user |
| `POST /users/login` | Authenticate and issue a JWT |
| `GET /users/me` | Read the authenticated user's profile |
| `GET /score/me` | Read the latest score (404 until one exists) |
| `POST /score/me/preview` | Preview an estimate and its point delta without saving |
| `POST /score/me/calculate` | Create an estimate from payment history, utilization and account age |
| `PUT /score/me` | Update a score supplied by the user |
| `POST /score/me/refresh` | Refresh the current record date |
| `GET /score/me/history` | Read score history |
| `GET /score/me/insights` | Get prioritized recommendations with reasons and next steps |
| `GET /health/users`, `/health/credit` | Check downstream service readiness through the gateway |

The score calculation is a transparent demonstration formula, not a FICO or bureau model. The dashboard previews changes as profile inputs move, then saves only when Calculate is selected. History includes point deltas and can be exported as JSON or CSV. Guidance is deterministic when `AI_API_KEY` is absent. If configured, the insight service can call an OpenAI-compatible chat-completions endpoint; it sends only the score value and falls back to local rules when the provider is unavailable. Kafka score events are off by default and enabled by Compose.

Controller and gateway errors use the same JSON fields: `timestamp`, `status`, `error`, `message`, and `path`. Local credit-score operations do not require Redis, Kafka, or SMTP: cache failures fall back to the database, event publishing is disabled by default, and mail failures are logged. Redis health checks are disabled in the default local profile and enabled in the cloud profile unless overridden.

The gateway's `/health/credit` route targets Credit's Actuator readiness group, which reports `UP` when the service and database are ready without treating optional Redis/Kafka/SMTP outages as a failure. `GET /score/me` returns `404` only when the authenticated user's score is not yet stored; after a successful calculation it returns the saved score.

## Run locally

### Docker Compose (recommended)

Copy `.env.example` to `.env`, set a local database username/password and generate a private 32+ byte JWT secret. Keep `.env` untracked; replace these values with managed secrets in shared or deployed environments. Then run from the repository root:

```shell
docker compose up --build
```

Open http://localhost:4200. The backend is available at http://localhost:8080; PostgreSQL data and Redis state persist in Docker volumes. Mailpit captures development email at http://localhost:8025. To stop the stack, use `docker compose down`; add `-v` only when intentionally deleting local database/cache data.

### Run services without containers

Each service has its own Maven wrapper. In a separate terminal for each service, run:

```powershell
cd userms\userms
.\mvnw.cmd spring-boot:run
```

Repeat with `credit\credit` and `cloudgateway\cloudgateway`. Each service defaults to its own in-memory H2 database and uses the local development JWT secret; set `JWT_SECRET` to a private random value of at least 32 bytes before exposing the services. The credit service uses Redis for caching and defaults to `localhost:6379`; Kafka listeners are disabled unless explicitly enabled. To run the Angular app separately:

```powershell
cd angular-frontend
npm ci
npm start
```

Redis is an optional cache during direct local runs: database reads and score writes continue if Redis is stopped. Kafka publishing is disabled by default, and mail delivery failures are logged without interrupting score operations.

After signing in, edit utilization, late payments, or account age to see an unsaved score preview and delta. Select **Calculate estimate** to persist it. The history panel provides JSON/CSV downloads, while Recent Activity and Service Readiness show saved score entries and the gateway/user/credit health checks.

## Configuration and deployment

Runtime settings use environment variables rather than source-controlled credentials: `JWT_SECRET`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, and `AI_API_KEY`. Local defaults are for development only.

Activate `cloud` with `SPRING_PROFILES_ACTIVE=cloud` when using Azure SQL or another managed relational database. `application-cloud.properties` defaults to the Microsoft SQL Server JDBC driver, applies Hikari pool limits and schema validation (`ddl-auto=validate`); provide a compatible `DB_URL`/`DB_DRIVER` when targeting another engine. Deploy schema changes separately and use an application database account with only the required schema privileges. Assign distinct migration and runtime accounts in the managed database. API authorization separates `USER` from `ADMIN`, while public registration stays least-privilege.

The Dockerfiles use multi-stage builds and run application processes as non-root users. Compose provides health checks and externalized state for local integration. For AWS, Azure, or Google Cloud, supply managed database, Redis, broker and mail endpoints through the environment/secret manager, expose only the gateway, and configure TLS and network policies at the platform edge. The application does not depend on a cloud-specific SDK.

## Build and tests

Run the backend test suites from each service folder:

```powershell
.\mvnw.cmd test
```

Create a production Angular build with `npm ci` followed by `npm run build` in `angular-frontend`. GitHub Actions runs all three Maven test suites and the Angular production build on pushes and pull requests.
