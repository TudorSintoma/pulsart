import { useRef, type KeyboardEvent } from 'react'
import { formatTime } from './formatTime'
import { SectionSelector, type Section } from './SectionSelector'

/** Shows where we are in the audio or video. Click, drag or use the arrow keys to jump. */
export function Timeline({
  time,
  duration,
  waveform,
  section,
  isNewSection,
  onSeek,
  onSkip,
  onSectionChange,
}: {
  time: number
  duration: number
  /** Loudness from 0 to 100, or null for a plain line (video, or a file we could not measure). */
  waveform: number[] | null
  /** Highlighted: what a comment is about. */
  section: Section | null
  /** Only a new section gets edges to drag, not the one of a saved comment. */
  isNewSection: boolean
  onSeek: (time: number) => void
  /** Called by the arrow keys: -1 is back, 1 is forward. */
  onSkip: (direction: -1 | 1) => void
  /** Lets someone select a section by dragging. Without it, dragging moves the position. */
  onSectionChange?: (section: Section | null) => void
}) {
  const input = useRef<HTMLInputElement>(null)
  const durationMs = Math.round(duration * 1000)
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
      {section && durationMs > 0 && (
        <div
          className="section"
          style={{
            left: `${(section.startMs / durationMs) * 100}%`,
            width: `${((section.endMs - section.startMs) / durationMs) * 100}%`,
          }}
        />
      )}
      <div className="playhead" style={{ left: `${played}%` }} />
      {/* Invisible, but it gives us mouse, touch, keyboard and screen reader support for free */}
      <input
        ref={input}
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
      {onSectionChange && durationMs > 0 && (
        <SectionSelector
          section={isNewSection ? section : null}
          durationMs={durationMs}
          onChange={onSectionChange}
          onJump={(ms) => {
            onSeek(ms / 1000)
            // So the arrow keys work after a click
            input.current?.focus({ preventScroll: true })
          }}
        />
      )}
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
