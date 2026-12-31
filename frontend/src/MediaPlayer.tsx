import { useRef, useState } from 'react'
import type { CommissionType } from './api'

/** Plays or shows one file, for the creative and the client. */
export function MediaPlayer({
  type,
  version,
  onExpired,
}: {
  type: CommissionType
  version: { number: number; fileName: string; fileUrl: string }
  /** Should fetch the version again, because the signed URL only works for a limited time. */
  onExpired: () => void
}) {
  const position = useRef(0)
  const playing = useRef(false)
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

  const media = {
    src: version.fileUrl,
    controls: true,
    preload: 'metadata',
    onError: handleError,
    onTimeUpdate: (e: { currentTarget: HTMLMediaElement }) => {
      // The browser also reports 0 while it loads a new URL. That must not erase the position.
      if (e.currentTarget.currentTime > 0) position.current = e.currentTarget.currentTime
    },
    onPlay: () => {
      playing.current = true
    },
    onPause: () => {
      playing.current = false
    },
    // After getting a new URL, continue where we were
    onLoadedMetadata: (e: { currentTarget: HTMLMediaElement }) => {
      triedNewUrl.current = false
      if (position.current > 0) e.currentTarget.currentTime = position.current
      if (playing.current) e.currentTarget.play().catch(() => {})
    },
  }

  if (broken) return <p className="error" role="alert">This file can't be played. Please reload the page.</p>
  return (
    <figure className="player">
      {type === 'AUDIO' && <audio {...media} />}
      {type === 'VIDEO' && <video {...media} playsInline />}
      {type === 'ARTWORK' && <img src={version.fileUrl} alt={version.fileName} onError={handleError} />}
      <figcaption>{version.fileName}</figcaption>
    </figure>
  )
}
