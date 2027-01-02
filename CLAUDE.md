# Pulsart

Feedback on audio and video for creatives and their clients. See `README.md` for the roadmap, setup and design decisions.

## Where we are

Read this first, and update it whenever a piece is finished.

- **Done and merged:** accounts, commissions, private client links (step 1), file upload and playing (step 2), waveform and video timeline (step 3), comments with time, pins and priority, review and approval (step 4).
- **Next, to finish the MVP, in this order:**
  - [x] Step 4a: comments with a moment or a time range, and the list
    - [x] `comment` table (V5)
    - [x] Backend in the `comment` package: clients add and list with `/api/shared/{token}/versions/{number}/comments`, the creative lists with `/api/commissions/{id}/versions/{number}/comments`
    - [x] Screen: `CommentForm` and `SectionSelector` (client only), `Markers` above the timeline, `CommentList`. `MediaPlayer` loads the comments, again when someone comes back to the tab
  - [x] Step 4b: pins for artwork and video (V6, `Picture`, `useDraft`)
  - [x] Step 4c: priority
    - [x] `priority` column on `comment` (V7): low, normal or high, normal by default
    - [x] Backend: clients can send a `priority` with a comment, and both lists return it
    - [x] Screen: choose it in `CommentForm`, show and sort by it in `CommentList`
  - [x] Step 4d: commission status, revision counting and approval
    - [x] The allowed moves, in `Commission`
    - [x] `revisions_used` on `commission` (V8), and the endpoints in the `review` package: `POST /api/commissions/{id}/ready-for-review`, `POST /api/shared/{token}/versions/{number}/request-changes` and `.../approve`
    - [x] Buttons: "Ready for review" in `VersionsPanel`, "Approve" and "Request changes" in `ReviewPanel` (client only)
  - [ ] Step 5 (now): put it online
    - [x] An upload URL works only once, so nobody can replace an approved file
    - [x] Sessions in PostgreSQL (V9, Spring Session, `SessionConfig`)
    - [x] Invite code for sign-up (`InviteCode`, the setting `INVITE_CODE`), and videos up to 500 MB
    - [x] Limits on logins, sign-ups and comments (`limit` package, `LoginLimitFilter`)
    - [x] One Docker image with the frontend inside the backend (`Dockerfile`, `FrontendConfig`; branch `docker`, not merged yet). CI builds it and checks that it starts
    - [ ] (next) Render, Neon and R2. Set `INVITE_CODE` (long and random) and `COOKIE_SECURE=true` there. Find out which header has the visitor's real address and cannot be made up, and set it as `CLIENT_ADDRESS_HEADER`. R2 needs a CORS rule for our address that allows `PUT` with the headers `content-type` and `if-none-match`
    - [ ] After the test: password reset and a domain
- **After the MVP:** custom order of comments, A/B switching, replies and resolving, releases.

Decisions:

- The browser sends files straight to storage with a signed URL. They never pass through our server. The URL is signed with `If-None-Match: *`, so the storage refuses a second upload (412).
- Allowed files by commission type: audio WAV, MP3, FLAC up to 500 MB; video MP4 up to 500 MB, because free storage has only 10 GB; artwork PNG, JPEG up to 50 MB. The server makes up the file key.
- A `version` row is saved only after the file is confirmed, so a failed upload leaves no version behind.
- The wave of an audio file is measured once, in the creative's browser during upload (`waveform.ts`), and saved with the version as 400 numbers from 0 to 100. It is null for video, artwork, files over 200 MB and files the browser cannot read, and then `Timeline` draws a plain line.
- `MediaPlayer` uses one `<video>` element for audio too, with our own buttons, so comment markers can work the same way on both.
- Local storage is SeaweedFS. Online it will be Cloudflare R2, through settings only.
- Sessions are stored in PostgreSQL, because free Render sleeps and would log everyone out. Limits are counted in memory. Redis only when there is more than one server.
- Comments (step 4): on audio and video for one moment or a time range; on artwork and video as a pin at a point in the picture. A video comment can have both a time and a pin.
- Comments stay on the version they were written on. For now only clients write them. Audio and video comments need a time, artwork comments cannot have one.
- A pin is saved in percent of the picture, so `Picture` keeps its box exactly as big as the image or video, without black bars. A pin is optional. On a video it belongs to the moment or section of its comment and only shows during it.
- `useDraft` holds the rules for a half-written comment. Text or a pin holds the moment, and without both it follows the player again.
- The client drags across the timeline to select a section, and a click still jumps. Nobody should have to play a section to select it.
- Comments are the main feature, so the creative reviews them in their own `CommentsPanel`. `VersionsPanel` only has files and upload.
- All comments of a version also appear together in one list for the creative. It can be sorted by time or by priority. A custom order comes after the MVP.
- Sorting by time or priority is not saved, so everyone sorts their own view. The numbers never change with the order, so they keep matching the markers and pins.
- New versions can be uploaded freely until the client approves one, which approves the whole commission.
- Status moves (step 4d): the creative presses "Ready for review" (in progress to in review), then the client presses "Request changes" (back to in progress, uses one revision) or "Approve". Comments and uploads never change the status. The server checks every move and answers 409 if it is not allowed.
- "Ready for review" is refused until the commission has a version, because the client would have nothing to review.
- Clients only decide about the latest version, so nobody approves one they have not seen. After the approval nothing can be uploaded, so the approved version stays the latest.
- Every move and every finished upload locks its commission (`findLocked...`), so two at the same moment cannot both count.
- A revision counts only when the client asks for changes. Going over the included number is allowed, and both sides see it as "4 of 3 used". They agree on the price themselves; blocking extra revisions comes after the MVP if it is needed.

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
- Image, only after changing the `Dockerfile`: `docker build -t pulsart .`

## Code rules

- Group backend code by feature (`account`, `commission`, `sharelink`, `version`, `comment`, `review`, `limit`, `storage`).
- Write request and response bodies as normal `...DTO` classes in their own files, not as records.
- Never edit a migration that is already on `main`. Add a new one.
- Every query for a creative's data includes the owner. Someone else's data answers 404.
- Clients open share links without an account. Check every link with `ShareLinkService`. Store only the SHA-256 hash of a link's secret, and never log the secret.
- Only `FileStorage` talks to the file storage.
