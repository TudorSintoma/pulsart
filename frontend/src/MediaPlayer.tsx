import { useEffect, useRef, useState, type SyntheticEvent } from 'react'
import type { CommissionType } from './api'
import { formatTime } from './formatTime'
import { Timeline } from './Timeline'

/** How far the skip buttons and the arrow keys jump, in seconds. */
const SKIP_SECONDS = 5

type PlayableVersion = { fileName: string; fileUrl: string; waveform: number[] | null }

/** Plays or shows one file, for the creative and the client. */
export function MediaPlayer({
  type,
  version,
  onExpired,
}: {
  type: CommissionType
  version: PlayableVersion
  /** Should fetch the version again, because the signed URL only works for a limited time. */
  onExpired: () => void
}) {
  const triedNewUrl = useRef(false)
  const [broken, setBroken] = useState(false)

  function handleError() {
    if (triedNewUrl.current) {
      setBroken(true)
    } else {
      triedNewUrl.current = true
      onExpired()
    }
  }

  if (broken) return <p className="error" role="alert">This file can't be played. Please reload the page.</p>
  return (
    <figure className="player">
      {type === 'ARTWORK' ? (
        <img src={version.fileUrl} alt={version.fileName} onError={handleError} />
      ) : (
        <TimedPlayer
          isVideo={type === 'VIDEO'}
          version={version}
          onError={handleError}
          onLoaded={() => {
            triedNewUrl.current = false
          }}
        />
      )}
      <figcaption>{version.fileName}</figcaption>
    </figure>
  )
}

/** Audio and video share the same buttons and timeline. */
function TimedPlayer({
  isVideo,
  version,
  onError,
  onLoaded,
}: {
  isVideo: boolean
  version: PlayableVersion
  onError: () => void
  onLoaded: () => void
}) {
  const media = useRef<HTMLVideoElement>(null)
  const [playing, setPlaying] = useState(false)
  const [time, setTime] = useState(0)
  const [duration, setDuration] = useState(0)
  const [volume, setVolume] = useState(1)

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

  function changeVolume(newVolume: number) {
    setVolume(newVolume)
    if (media.current) media.current.volume = newVolume
  }

  function handleLoaded(event: SyntheticEvent<HTMLVideoElement>) {
    onLoaded()
    setDuration(event.currentTarget.duration)
    // After getting a new URL, continue where we were
    if (time > 0) event.currentTarget.currentTime = time
    if (playing) play()
  }

  return (
    <>
      {/* A video element plays audio files too, so one element is enough */}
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
      <Timeline time={time} duration={duration} waveform={version.waveform} onSeek={seek} onSkip={skip} />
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
    </>
  )
}

function showFullscreen(video: HTMLVideoElement | null) {
  // iPhones only know their own older method
  const element = video as (HTMLVideoElement & { webkitEnterFullscreen?: () => void }) | null
  if (element?.requestFullscreen) void element.requestFullscreen()
  else element?.webkitEnterFullscreen?.()
}
