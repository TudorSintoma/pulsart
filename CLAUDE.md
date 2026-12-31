# Pulsart

Feedback on audio and video for creatives and their clients. See `README.md` for the roadmap, setup and design decisions.

## Where we are

Read this first, and update it whenever a piece is finished.

- **Done:** accounts, commissions, private client links (step 1, merged).
- **Now:** step 2, file upload for audio, video and artwork, on the branch `file-upload`.
  - [x] `version` table (V3), entity, repository, `VersionDTO`, `GET /api/commissions/{id}/versions`
  - [x] Storage: `StorageConfig` and `FileStorage` (S3 API), SeaweedFS in `compose.yaml`
  - [x] `POST .../versions/upload-url`: checks owner, type and size, returns a signed upload URL (`VersionService`, `FileRules`)
  - [x] `POST .../versions`: confirms the file with `FileStorage.findSize`, then saves the next version
  - [x] Upload screen with progress (`VersionsPanel`, `upload.ts`)
  - [x] Play a version (`MediaPlayer`), for the creative and through the client link
- **Next, to finish the MVP:** step 3 waveform player for audio, step 4 timed comments, step 5 put it online.
- **After the MVP:** A/B switching, revision counting and approval, artwork pins, releases.

Decisions:

- The browser sends files straight to storage with a signed URL. They never pass through our server.
- Allowed files by commission type: audio WAV, MP3, FLAC up to 500 MB; video MP4 up to 2 GB; artwork PNG, JPEG up to 50 MB. The server makes up the file key.
- A `version` row is saved only after the file is confirmed, so a failed upload leaves no version behind.
- Local storage is SeaweedFS. Online it will be Cloudflare R2, through settings only.
- Redis for sessions and login rate limiting comes in step 5, when the app goes online.
- Comments (step 4): on audio and video for one moment or a time range; on artwork and video as a pin at a point in the picture. A video comment can have both a time and a pin.
- All comments of a version also appear together in one list for the creative. The client chooses its order: by time, by priority or a custom order.
- New versions can be uploaded freely until the client approves one, which approves the whole commission.
- A revision counts only when the client asks for changes. Going over the included number is allowed, and the creative decides whether to accept or block it (step 7).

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
- Storage, only needed for trying real uploads: set both values in `.env`, then `docker compose up -d storage`. The tests do not need it.
- Frontend: `cd frontend && npm run lint && npm run build`

## Code rules

- Group backend code by feature (`account`, `commission`, `sharelink`, `version`, `storage`).
- Write request and response bodies as normal `...DTO` classes in their own files, not as records.
- Never edit a migration that is already on `main`. Add a new one.
- Every query for a creative's data includes the owner. Someone else's data answers 404.
- Clients open share links without an account. Store only the SHA-256 hash of a link's secret, and never log the secret.
- Only `FileStorage` talks to the file storage.
