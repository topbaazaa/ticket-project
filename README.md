# Event Ticketing Platform (Java 21 Microservices + React 19 Frontend)

Full-stack **Event Ticketing Microservices Platform** built with **Java 21 + Spring Boot 3.4** (Backend) and **React 19 + TypeScript + Vite + Tailwind CSS v4** (Frontend), fully containerized with Docker Compose.

## Repository Structure

```text
ticket-project/
├── event-ticketing-platform/   # Backend: 4 Spring Boot Microservices + PostgreSQL + Kafka (KRaft) + Kafka UI
│   ├── event-service/          # Port 8081 — Layered Architecture + NamedParameterJdbcTemplate + RowMapper + Flyway
│   ├── booking-service/        # Port 8082 — Hexagonal + Atomic/Pessimistic/Optimistic Locking + Idempotency + Kafka AFTER_COMMIT
│   ├── payment-service/        # Port 8083 — Kafka Consumer (payment-group) + Idempotent Consumer + Retry/DLT
│   └── notification-service/   # Port 8084 — Kafka Fan-out Consumer (notification-group)
└── event-ticketing-web/        # Frontend: Port 3000 (Docker/Nginx) or 5173 (Vite Dev) — React 19 + TypeScript
```

## Quick Start (Docker)

### 1. Start Backend + Infrastructure (`PostgreSQL`, `Kafka`, `Kafka UI`, 4 Services)

```bash
cd event-ticketing-platform
cp .env.example .env   # Optional: customize local DB/JWT secrets
docker compose up -d --build
```

### 2. Start Frontend (`React 19 + Nginx`)

```bash
cd event-ticketing-web
cp .env.example .env   # Optional: customize API URLs
docker compose up -d --build
```

## URLs

| Service | URL |
| :--- | :--- |
| **Web Frontend (React 19)** | http://localhost:3000 |
| **event-service Swagger UI** | http://localhost:8081/swagger-ui.html |
| **booking-service Swagger UI** | http://localhost:8082/swagger-ui.html |
| **payment-service Swagger UI** | http://localhost:8083/swagger-ui.html |
| **notification-service Swagger UI** | http://localhost:8084/swagger-ui.html |
| **Kafka UI** | http://localhost:8090 |

For detailed architecture, testing instructions, and local development guides, see:
- [event-ticketing-platform/README.md](./event-ticketing-platform/README.md)
- [event-ticketing-web/README.md](./event-ticketing-web/README.md)
