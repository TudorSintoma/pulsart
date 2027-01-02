# Pulsart

**Feedback, right on the beat.** Pulsart helps mixing engineers, video editors and other creatives run client commissions, with feedback pinned to the exact moment in a track or video.

> Early development. Accounts, commissions, private client links and file upload work today; see the roadmap for what comes next.

## Roadmap

- [x] Accounts with secure, session-based login
- [x] Create and list commissions
- [x] Private client links, no account needed
- [x] File upload for audio, video and artwork
- [x] Waveform player for audio, and a timeline for video
- [x] Comments on a moment or a time range, without an account
- [ ] Replies and resolving
- [ ] Versions with instant A/B switching at the same position
- [x] Revision count and final approval
- [x] Video, using the same comment system
- [x] Pinned comments on artwork and video
- [ ] Releases that group a mix, a video and a cover

## Running locally

You need Java 21 and Node.js 22.

**Backend** (http://localhost:8080)

```bash
cd backend
./mvnw spring-boot:test-run    # Windows: .\mvnw.cmd spring-boot:test-run
```

This starts a temporary PostgreSQL for you, and its data is deleted when you stop the app. Uploading files also needs the storage, which runs in Docker:

```bash
cp .env.example .env           # then set both passwords, before starting the backend
docker compose up -d storage
```

To keep your data as well, run the database in Docker too:

```bash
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

**The whole app as one image**, the way it runs online. Spring Boot also serves the React app, so there is only one address:

```bash
docker build -t pulsart .
```

All settings are environment variables, listed in `backend/src/main/resources/application.properties`.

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
| File storage | Any storage with the S3 API. SeaweedFS in development |
| Frontend | React, TypeScript, Vite |

Some decisions worth knowing:

- **Session cookies instead of tokens in the browser.** Scripts cannot read an HttpOnly cookie, and logging out really ends the session. The cost is that CSRF protection is required. Sessions are kept in PostgreSQL, so a restart does not log anyone out.
- **Code is grouped by feature** (`account`, `commission`, `sharelink`), so everything about one topic sits together.
- **Ownership is part of every query.** Another creative's commission answers "not found".
- **Share links store only a hash.** The link holds a random secret and the database holds its SHA-256, so leaked data does not contain working links. The full link is shown once.
- **Files never pass through the backend.** The browser sends them straight to the storage with a signed URL that is limited to one file, type and size. A version is saved only after the storage confirms the file.
- **Flyway owns the schema.** Hibernate only checks that the code matches it.

### Known limitations

- Limits on logins, sign-ups and comments are counted in memory, so a restart clears them.
- There is no email verification or password reset yet.
