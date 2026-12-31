import type { KeyboardEvent } from 'react'
import { formatTime } from './formatTime'

/** Shows where we are in the audio or video. Click, drag or use the arrow keys to jump. */
export function Timeline({
  time,
  duration,
  waveform,
  onSeek,
  onSkip,
}: {
  time: number
  duration: number
  /** Loudness from 0 to 100, or null for a plain line (video, or a file we could not measure). */
  waveform: number[] | null
  onSeek: (time: number) => void
  /** Called by the arrow keys: -1 is back, 1 is forward. */
  onSkip: (direction: -1 | 1) => void
}) {
  const played = duration > 0 ? (time / duration) * 100 : 0

  function handleKey(event: KeyboardEvent) {
    if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') return
    event.preventDefault()
    onSkip(event.key === 'ArrowLeft' ? -1 : 1)
  }

  return (
    <div className={waveform ? 'timeline wave' : 'timeline'}>
      {/* The same shape twice: grey below, coloured on top and cut off at the current time */}
      <Shape waveform={waveform} />
      <div className="played" style={{ clipPath: `inset(0 ${100 - played}% 0 0)` }}>
        <Shape waveform={waveform} />
      </div>
      <div className="playhead" style={{ left: `${played}%` }} />
      {/* Invisible, but it gives us mouse, touch, keyboard and screen reader support for free */}
      <input
        type="range"
        min={0}
        max={duration || 1}
        step={0.1}
        value={time}
        disabled={!duration}
        aria-label="Position"
        aria-valuetext={`${formatTime(time)} of ${formatTime(duration)}`}
        onKeyDown={handleKey}
        onChange={(e) => onSeek(Number(e.currentTarget.value))}
      />
    </div>
  )
}

function Shape({ waveform }: { waveform: number[] | null }) {
  if (!waveform) return <div className="line" />
  // One vertical stroke per bar, growing up and down from the middle
  const path = waveform
    .map((loudness, i) => {
      const height = Math.max(1, loudness / 2)
      return `M${i + 0.5} ${50 - height}V${50 + height}`
    })
    .join('')
  return (
    <svg viewBox={`0 0 ${waveform.length} 100`} preserveAspectRatio="none" aria-hidden="true">
      <path d={path} />
    </svg>
  )
}
