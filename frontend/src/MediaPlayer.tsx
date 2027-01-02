import { useCallback, useEffect, useRef, useState, type SyntheticEvent } from 'react'
import { api, type CommissionType, type NewComment, type VersionComment } from './api'
import { CommentForm } from './CommentForm'
import { CommentList } from './CommentList'
import { formatMoment, formatTime } from './formatTime'
import { Markers } from './Markers'
import { Picture, type PictureSize } from './Picture'
import type { Section } from './SectionSelector'
import { Timeline } from './Timeline'
import { useDraft, type Pin } from './useDraft'

/** How far the skip buttons and the arrow keys jump, in seconds. */
const SKIP_SECONDS = 5

/** How long the pin of one moment stays on a playing video. */
const PIN_MS = 2000

type PlayableVersion = { fileName: string; fileUrl: string; waveform: number[] | null }

/** Plays or shows one file, with its comments if there is a commentsPath. */
export function MediaPlayer({
  type,
  version,
  commentsPath,
  canComment = false,
  onExpired,
}: {
  type: CommissionType
  version: PlayableVersion
  /** Where the comments of this version are, see api.ts. */
  commentsPath?: string
  canComment?: boolean
  /** Should fetch the version again, because the signed URL only works for a limited time. */
  onExpired: () => void
}) {
  const triedNewUrl = useRef(false)
  const [broken, setBroken] = useState(false)
  const [comments, setComments] = useState<VersionComment[] | null>(null)
  const [error, setError] = useState('')

  const loadComments = useCallback(async () => {
    if (!commentsPath) return
    await api.comments(commentsPath).then(
      (loaded) => {
        setComments(loaded)
        setError('')
      },
      (e: Error) => setError(e.message),
    )
  }, [commentsPath])

  // Load them now, and again whenever someone comes back to this tab
  useEffect(() => {
    void loadComments()
    window.addEventListener('focus', loadComments)
    return () => window.removeEventListener('focus', loadComments)
  }, [loadComments])

  async function addComment(comment: NewComment) {
    if (!commentsPath) return
    await api.addComment(commentsPath, comment)
    // Ask for the whole list, so it is in the right order and has everyone's comments
    await loadComments()
  }

  function handleError() {
    if (triedNewUrl.current) {
      setBroken(true)
    } else {
      triedNewUrl.current = true
      onExpired()
    }
  }

  const onAdd = canComment ? addComment : undefined
  return (
    <div className={`player ${type.toLowerCase()}`}>
      {broken && <p className="error" role="alert">This file can't be played. Please reload the page.</p>}
      {broken && <CommentList comments={comments ?? []} />}
      {!broken && type === 'ARTWORK' && (
        <ArtworkViewer
          version={version}
          comments={comments ?? []}
          onAdd={onAdd}
          onError={handleError}
          onLoaded={() => {
            triedNewUrl.current = false
          }}
        />
      )}
      {!broken && type !== 'ARTWORK' && (
        <TimedPlayer
          isVideo={type === 'VIDEO'}
          version={version}
          comments={commentsPath ? (comments ?? []) : undefined}
          onAdd={onAdd}
          onError={handleError}
          onLoaded={() => {
            triedNewUrl.current = false
          }}
        />
      )}
      {comments?.length === 0 && (
        <p>{canComment ? 'No comments yet.' : 'No comments yet. Your client can add them with their private link.'}</p>
      )}
      {error && <p className="error" role="alert">{error}</p>}
    </div>
  )
}

/** An image with pins. A client can click it right away. */
function ArtworkViewer({
  version,
  comments,
  onAdd,
  onError,
  onLoaded,
}: {
  version: PlayableVersion
  comments: VersionComment[]
  onAdd?: (comment: NewComment) => Promise<void>
  onError: () => void
  onLoaded: () => void
}) {
  const picture = useRef<HTMLDivElement>(null)
  const [size, setSize] = useState<PictureSize | null>(null)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const draft = useDraft(null)

  function handleLoaded(event: SyntheticEvent<HTMLImageElement>) {
    onLoaded()
    setSize({ width: event.currentTarget.naturalWidth, height: event.currentTarget.naturalHeight })
  }

  return (
    <>
      <Picture
        ref={picture}
        size={size}
        maxWidth={size?.width}
        comments={comments.map((comment) => ({ comment, isVisible: true }))}
        selectedId={selectedId}
        draftPin={draft.pin}
        onSelect={(comment) => setSelectedId(comment.id)}
        onPlace={onAdd && draft.setPin}
      >
        <img src={version.fileUrl} alt={version.fileName} onLoad={handleLoaded} onError={onError} />
      </Picture>
      {onAdd && (
        <p className="hint">
          {draft.pin ? 'Click again to move your pin.' : 'Click the picture to pin your comment to a spot.'}
          {draft.pin && <button className="link" onClick={() => draft.setPin(null)}>Remove pin</button>}
        </p>
      )}
      <p className="file-name">{version.fileName}</p>
      {onAdd && <CommentForm draft={draft} nowMs={null} onAdd={onAdd} />}
      <CommentList
        comments={comments}
        selectedId={selectedId}
        onSelect={(comment) => {
          setSelectedId(comment.id)
          picture.current?.scrollIntoView({ block: 'nearest' })
        }}
      />
    </>
  )
}

/** Audio and video share the same buttons and timeline. */
function TimedPlayer({
  isVideo,
  version,
  comments,
  onAdd,
  onError,
  onLoaded,
}: {
  isVideo: boolean
  version: PlayableVersion
  /** Left out where only the file matters. */
  comments?: VersionComment[]
  /** Left out for the creative, who only reads comments for now. */
  onAdd?: (comment: NewComment) => Promise<void>
  onError: () => void
  onLoaded: () => void
}) {
  const media = useRef<HTMLVideoElement>(null)
  const picture = useRef<HTMLDivElement>(null)
  const [playing, setPlaying] = useState(false)
  const [time, setTime] = useState(0)
  const [duration, setDuration] = useState(0)
  const [volume, setVolume] = useState(1)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [size, setSize] = useState<PictureSize | null>(null)
  // On a video a click plays or pauses, so placing a pin has to be switched on
  const [isPlacing, setIsPlacing] = useState(false)
  const nowMs = Math.round(time * 1000)
  const draft = useDraft(nowMs)

  // While playing, read the position before every screen refresh, so the line moves smoothly
  useEffect(() => {
    if (!playing) return
    let frame = requestAnimationFrame(function update() {
      // The browser reports 0 while it loads a new URL. That must not erase our position.
      if (media.current?.currentTime) setTime(media.current.currentTime)
      frame = requestAnimationFrame(update)
    })
    return () => cancelAnimationFrame(frame)
  }, [playing])

  // A new version object can carry the very same URL. Then the browser does not load it again by itself.
  useEffect(() => {
    if (media.current?.error) media.current.src = version.fileUrl
  }, [version])

  function play() {
    media.current?.play().catch((error: DOMException) => {
      // Only this error means the browser refused to play. Replacing an expired URL also
      // interrupts play(), but then handleLoaded starts it again.
      if (error.name === 'NotAllowedError') setPlaying(false)
    })
  }

  function togglePlay() {
    // Not in onPlay: that event can arrive late, after someone already pressed "Add pin"
    setIsPlacing(false)
    if (playing) media.current?.pause()
    else play()
  }

  function seek(newTime: number) {
    setTime(newTime)
    if (media.current) media.current.currentTime = newTime
  }

  function skip(direction: -1 | 1) {
    // Never before the start or after the end
    seek(Math.min(duration, Math.max(0, time + direction * SKIP_SECONDS)))
  }

  function selectComment(comment: VersionComment) {
    setSelectedId(comment.id)
    if (comment.startMs !== null) seek(comment.startMs / 1000)
  }

  function changeSection(newSection: Section | null) {
    draft.setSection(newSection)
    // The old highlight would only distract
    setSelectedId(null)
  }

  function startPlacing() {
    media.current?.pause()
    setIsPlacing(true)
  }

  function placePin(pin: Pin) {
    draft.setPin(pin)
    setIsPlacing(false)
  }

  /** Only while the video shows what the comment is about. */
  function isPinVisible({ startMs, endMs }: VersionComment) {
    return startMs !== null && nowMs >= startMs && nowMs <= (endMs ?? startMs + PIN_MS)
  }

  function changeVolume(newVolume: number) {
    setVolume(newVolume)
    if (media.current) media.current.volume = newVolume
  }

  function handleLoaded(event: SyntheticEvent<HTMLVideoElement>) {
    onLoaded()
    setDuration(event.currentTarget.duration)
    setSize({ width: event.currentTarget.videoWidth, height: event.currentTarget.videoHeight })
    // After getting a new URL, continue where we were
    if (time > 0) event.currentTarget.currentTime = time
    if (playing) play()
  }

  // What to highlight: the section someone is selecting, or else the one of the comment they clicked
  const selected = comments?.find((comment) => comment.id === selectedId)
  const selectedSection =
    selected && selected.startMs !== null && selected.endMs !== null
      ? { startMs: selected.startMs, endMs: selected.endMs }
      : null

  // A video element plays audio files too, so one element is enough
  const video = (
    <video
      ref={media}
      src={version.fileUrl}
      hidden={!isVideo}
      preload="metadata"
      playsInline
      onClick={togglePlay}
      onPlay={() => setPlaying(true)}
      onPause={() => setPlaying(false)}
      onLoadedMetadata={handleLoaded}
      onError={onError}
    />
  )

  return (
    <>
      <div className="stage">
        {isVideo ? (
          <Picture
            ref={picture}
            size={size}
            comments={(comments ?? []).map((comment) => ({ comment, isVisible: isPinVisible(comment) }))}
            selectedId={selectedId}
            draftPin={draft.pin}
            onSelect={selectComment}
            onPlace={isPlacing ? placePin : undefined}
          >
            {video}
          </Picture>
        ) : (
          video
        )}
        {isVideo && onAdd && duration > 0 && (
          <p className="hint">
            {isPlacing && 'Click the spot in the video.'}
            {!isPlacing && (
              <button className="link" onClick={startPlacing}>{draft.pin ? 'Move pin' : 'Add pin'}</button>
            )}
            {isPlacing && <button className="link" onClick={() => setIsPlacing(false)}>Cancel</button>}
            {!isPlacing && draft.pin && <button className="link" onClick={() => draft.setPin(null)}>Remove pin</button>}
          </p>
        )}
        {comments && (
          <Markers
            comments={comments}
            draftMs={draft.isHeld ? draft.startMs : null}
            durationMs={duration * 1000}
            selectedId={selectedId}
            onSelect={selectComment}
          />
        )}
        <Timeline
          time={time}
          duration={duration}
          waveform={version.waveform}
          section={draft.section ?? selectedSection}
          isNewSection={draft.section !== null}
          onSeek={seek}
          onSkip={skip}
          onSectionChange={onAdd && changeSection}
        />
        {onAdd && (
          <p className="hint">
            {draft.section ? `Selected ${formatMoment(draft.section.startMs, draft.section.endMs)}` : 'Click to jump. Drag to select a section.'}
          </p>
        )}
        <div className="controls">
          <button className="primary" disabled={!duration} onClick={togglePlay}>{playing ? 'Pause' : 'Play'}</button>
          <div className="skip">
            <button className="link" disabled={!duration} aria-label={`Back ${SKIP_SECONDS} seconds`} onClick={() => skip(-1)}>◀ {SKIP_SECONDS}s</button>
            <button className="link" disabled={!duration} aria-label={`Forward ${SKIP_SECONDS} seconds`} onClick={() => skip(1)}>{SKIP_SECONDS}s ▶</button>
          </div>
          <span className="time">{formatTime(time)} / {formatTime(duration)}</span>
          <label className="volume">
            Volume
            <input
              type="range"
              min={0}
              max={1}
              step={0.05}
              value={volume}
              onChange={(e) => changeVolume(Number(e.currentTarget.value))}
            />
          </label>
          {isVideo && (
            <button className="link" onClick={() => showFullscreen(media.current)}>Full screen</button>
          )}
        </div>
        <p className="file-name">{version.fileName}</p>
      </div>
      {onAdd && duration > 0 && (
        <CommentForm draft={draft} nowMs={nowMs} onWrite={() => media.current?.pause()} onAdd={onAdd} />
      )}
      {comments && (
        <CommentList
          comments={comments}
          selectedId={selectedId}
          onSelect={(comment) => {
            selectComment(comment)
            picture.current?.scrollIntoView({ block: 'nearest' })
          }}
        />
      )}
    </>
  )
}

function showFullscreen(video: HTMLVideoElement | null) {
  // iPhones only know their own older method
  const element = video as (HTMLVideoElement & { webkitEnterFullscreen?: () => void }) | null
  if (element?.requestFullscreen) void element.requestFullscreen()
  else element?.webkitEnterFullscreen?.()
}
