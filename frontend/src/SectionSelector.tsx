import { useRef, type KeyboardEvent, type PointerEvent } from 'react'
import { formatTime } from './formatTime'

export type Section = { startMs: number; endMs: number }

/** A shorter movement is a click with a shaky hand, not a drag. In pixels. */
const DRAG_DISTANCE = 5
const SHORTEST_MS = 1000

type Drag = {
  /** The side that stays where it is */
  anchorMs: number
  /** From the mouse to the edge someone grabbed, so the edge doesn't jump */
  offsetMs: number
  onEdge: boolean
  startX: number
  before: Section | null
  result: Section | null
}

/** Lies over the timeline: a click jumps, dragging selects a section, and its edges can be moved. */
export function SectionSelector({
  section,
  durationMs,
  onJump,
  onChange,
}: {
  section: Section | null
  durationMs: number
  onJump: (ms: number) => void
  onChange: (section: Section | null) => void
}) {
  const drag = useRef<Drag | null>(null)

  function msAt(event: PointerEvent<HTMLElement>) {
    const box = event.currentTarget.getBoundingClientRect()
    return Math.round(((event.clientX - box.left) / box.width) * durationMs)
  }

  function start(event: PointerEvent<HTMLElement>) {
    if (event.button !== 0 || !event.isPrimary) return
    // Keep getting the movements, even outside the timeline
    event.currentTarget.setPointerCapture(event.pointerId)
    const ms = msAt(event)
    const edge = (event.target as HTMLElement).dataset.edge
    const moving = section && (edge === 'start' ? section.startMs : section.endMs)
    drag.current = {
      anchorMs: section && edge ? (edge === 'start' ? section.endMs : section.startMs) : ms,
      offsetMs: edge && moving !== null ? moving - ms : 0,
      onEdge: !!edge,
      startX: event.clientX,
      before: section,
      result: null,
    }
  }

  function move(event: PointerEvent<HTMLElement>) {
    const current = drag.current
    if (!current) return
    if (!current.result && Math.abs(event.clientX - current.startX) < DRAG_DISTANCE) return
    current.result = toSection(current.anchorMs, msAt(event) + current.offsetMs, durationMs)
    onChange(current.result)
  }

  function end(event: PointerEvent<HTMLElement>) {
    const current = drag.current
    drag.current = null
    if (current?.result) onJump(current.result.startMs)
    else if (current && !current.onEdge) onJump(Math.min(durationMs, Math.max(0, msAt(event))))
  }

  /** On a phone, the browser takes over when the finger scrolls the page instead. */
  function cancel() {
    if (drag.current?.result) onChange(drag.current.before)
    drag.current = null
  }

  const percent = (ms: number) => `${(ms / durationMs) * 100}%`
  return (
    <div className="selector" onPointerDown={start} onPointerMove={move} onPointerUp={end} onPointerCancel={cancel}>
      {section && (
        <>
          <Edge edge="start" ms={section.startMs} left={percent(section.startMs)} durationMs={durationMs}
            onMove={(ms) => onChange({ ...section, startMs: Math.min(Math.max(0, ms), section.endMs - SHORTEST_MS) })} />
          <Edge edge="end" ms={section.endMs} left={percent(section.endMs)} durationMs={durationMs}
            onMove={(ms) => onChange({ ...section, endMs: Math.max(Math.min(durationMs, ms), section.startMs + SHORTEST_MS) })} />
        </>
      )}
    </div>
  )
}

/** The mouse is handled by the selector. This adds the arrow keys, one second at a time. */
function Edge({ edge, ms, left, durationMs, onMove }: {
  edge: 'start' | 'end'
  ms: number
  left: string
  durationMs: number
  onMove: (ms: number) => void
}) {
  function handleKey(event: KeyboardEvent) {
    if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') return
    event.preventDefault()
    onMove(ms + (event.key === 'ArrowLeft' ? -1000 : 1000))
  }

  return (
    <div
      className={`edge ${edge}`}
      data-edge={edge}
      style={{ left }}
      role="slider"
      tabIndex={0}
      aria-label={edge === 'start' ? 'Start of the section' : 'End of the section'}
      aria-valuemin={0}
      aria-valuemax={durationMs}
      aria-valuenow={ms}
      aria-valuetext={formatTime(ms / 1000)}
      onKeyDown={handleKey}
    />
  )
}

/** Works in both directions, stays inside the file and is never too short to read. */
function toSection(anchorMs: number, movedMs: number, durationMs: number): Section {
  const inside = (ms: number) => Math.min(durationMs, Math.max(0, ms))
  let startMs = inside(Math.min(anchorMs, movedMs))
  let endMs = inside(Math.max(anchorMs, movedMs))
  if (endMs - startMs < SHORTEST_MS) {
    endMs = inside(startMs + SHORTEST_MS)
    startMs = inside(endMs - SHORTEST_MS)
  }
  return { startMs, endMs }
}
