# 🛡️ unDOOMscroll

[![CI](https://github.com/Lewas88/unDOOMscroll/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Lewas88/unDOOMscroll/actions/workflows/ci.yml)

Take back your focus: block distracting apps and websites on a schedule, during focus sessions, or after a few minutes of use, at the DNS level with [NextDNS](https://nextdns.io).

> [!NOTE]
> **Work in progress.** Progress is tracked in the [milestones](../../milestones).

## ✨ Planned features

- **Block now:** block apps (TikTok, Instagram, YouTube…) and custom domains with one click.
- **Focus sessions:** block for a set time with a countdown; everything unblocks when it ends.
- **Schedules:** rules like "weekdays, 9:00–14:00, block social media".
- **Usage limits:** "after 5 minutes of Instagram, block it for an hour", detected from the NextDNS live query log.
- **History and stats:** what was blocked, when and why, and your weekly focus time.
- **Unblock with friction:** wait a few minutes before a block can be lifted.
- **Demo mode:** try it without a NextDNS account.

## 🧰 Tech stack

| Part | Technology |
| --- | --- |
| Backend | Java 25, Spring Boot 4 (Web, Security + JWT, Data JPA, Scheduling), Flyway |
| Database | PostgreSQL |
| Frontend | React, TypeScript, Vite, TanStack Query |
| Testing | JUnit 5, Mockito, WireMock, Testcontainers, Vitest, Playwright |
| Quality and delivery | GitHub Actions, Spotless, JaCoCo, Docker |

## ⚡ Run it locally

**Requirements:** Docker with Docker Compose.

```bash
cp .env.example .env
# Set JWT_SECRET and ENCRYPTION_KEY in .env, each with: openssl rand -base64 32
docker compose up --build
```

| Service | URL |
| --- | --- |
| Frontend | http://localhost:5173 |
| Backend API | http://localhost:8080 (health: `/actuator/health`) |
| PostgreSQL | `localhost:5432` |

All ports and credentials are set in `.env`.

### Developing without Docker

Start only the database with `docker compose up db`, then:

```bash
export JWT_SECRET=$(openssl rand -base64 32) ENCRYPTION_KEY=$(openssl rand -base64 32)
cd backend && ./mvnw spring-boot:run   # Java 25
cd frontend && npm ci && npm run dev    # Node 24
```

Run the checks that CI runs with `./mvnw verify` in `backend/` and `npm run lint && npm run typecheck && npm test` in `frontend/`.

## 💡 Why

I first built a tiny page that toggled TikTok on my NextDNS profile, with the API key right in the frontend. unDOOMscroll is that idea done properly: a backend that keeps your key encrypted, schedules and usage limits that apply themselves, and tests for all of it.

## 📄 License

[MIT](LICENSE)
