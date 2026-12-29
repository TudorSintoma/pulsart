# Pulsart

Feedback on audio and video for creatives and their clients. See `README.md` for the roadmap, setup and design decisions.

## Git

- Never add Claude as an author or co-author. No `Co-Authored-By: Claude` or "Generated with Claude Code" lines in commits or pull requests.
- Commit and push only when asked. Work on a branch, then open a pull request to `main`.
- Never commit `.env` or other secrets.

## Way of working

- Take one small step at a time, and explain it simply using this project's code.
- Order for a feature: migration, backend with tests, screen, pull request.
- Keep to the current roadmap item.

## Checks

- Backend: `cd backend && ./mvnw test` (Java 21, no Docker needed)
- Frontend: `cd frontend && npm run lint && npm run build`

## Code rules

- Group backend code by feature (`account`, `commission`, `sharelink`, `version`).
- Write request and response bodies as normal `...DTO` classes in their own files, not as records.
- Never edit a migration that is already on `main`. Add a new one.
- Every query for a creative's data includes the owner. Someone else's data answers 404.
- Clients open share links without an account. Store only the SHA-256 hash of a link's secret, and never log the secret.
