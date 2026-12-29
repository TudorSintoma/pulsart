# Pulsart

**Feedback, right on the beat.** Pulsart helps mixing engineers, video editors and other creatives run client commissions, with feedback pinned to the exact moment in a track or video.

> Early development. Accounts, commissions and private client links work today; see the roadmap for what comes next.

## Roadmap

- [x] Accounts with secure, session-based login
- [x] Create and list commissions
- [x] Private client links, no account needed
- [ ] File upload for audio, video and artwork
- [ ] Waveform player for audio
- [ ] Comments on a moment or a time range, with replies and resolving
- [ ] Versions with instant A/B switching at the same position
- [ ] Revision count and final approval
- [ ] Video, using the same comment system
- [ ] Artwork with pinned comments
- [ ] Releases that group a mix, a video and a cover

## Running locally

You need Java 21 and Node.js 22.

**Backend** (http://localhost:8080)

```bash
cd backend
./mvnw spring-boot:test-run    # Windows: .\mvnw.cmd spring-boot:test-run
```

This starts a temporary PostgreSQL for you, and its data is deleted when you stop the app. To keep your data, use Docker instead:

```bash
cp .env.example .env           # then set both passwords
docker compose up -d
cd backend
./mvnw spring-boot:run
```

**Frontend** (http://localhost:5173)

```bash
cd frontend
npm install
npm run dev
```

## Tests

```bash
cd backend && ./mvnw test
cd frontend && npm run lint && npm run build
```

Backend tests send real HTTP-style requests through the security rules to a real PostgreSQL. Docker is not needed.

## How it is built

| Part | Technology |
|---|---|
| Backend | Java 21, Spring Boot, Spring Security, Spring Data JPA |
| Database | PostgreSQL, with Flyway migrations in `backend/src/main/resources/db/migration` |
| Frontend | React, TypeScript, Vite |

Some decisions worth knowing:

- **Session cookies instead of tokens in the browser.** Scripts cannot read an HttpOnly cookie, and logging out really ends the session. The cost is that CSRF protection is required.
- **Code is grouped by feature** (`account`, `commission`, `sharelink`), so everything about one topic sits together.
- **Ownership is part of every query.** Another creative's commission answers "not found".
- **Share links store only a hash.** The link holds a random secret and the database holds its SHA-256, so leaked data does not contain working links. The full link is shown once.
- **Flyway owns the schema.** Hibernate only checks that the code matches it.

### Known limitations

- Login attempts are not rate limited yet.
- There is no email verification or password reset yet.
- Sessions are kept in memory, so restarting the backend logs everyone out.
