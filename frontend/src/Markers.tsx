import type { VersionComment } from './api'
import { formatMoment } from './formatTime'

/** The time a new comment will get, while someone is still writing it. */
export type Draft = { startMs: number; endMs: number | null }

/** The numbered comments above the timeline, each at its own time. A range also gets a bar. */
export function Markers({
  comments,
  draft,
  durationMs,
  selectedId,
  onSelect,
}: {
  comments: VersionComment[]
  draft: Draft | null
  durationMs: number
  selectedId: number | null
  onSelect: (comment: VersionComment) => void
}) {
  // Before the file is loaded we don't know how long it is, so not where 1:42 is either
  if (!durationMs) return <div className="markers" />
  const percent = (ms: number) => Math.min(100, (ms / durationMs) * 100)

  return (
    <div className="markers">
      {comments.map((comment, i) => {
        const { startMs, endMs } = comment
        if (startMs === null) return null
        return (
          <div key={comment.id} className={comment.id === selectedId ? 'selected' : undefined}>
            {endMs !== null && (
              <span className="range" style={{ left: `${percent(startMs)}%`, width: `${percent(endMs) - percent(startMs)}%` }} />
            )}
            <button
              style={{ left: `${percent(startMs)}%` }}
              title={comment.text}
              aria-label={`Comment ${i + 1} at ${formatMoment(startMs, endMs)}`}
              onClick={() => onSelect(comment)}
            >
              {i + 1}
            </button>
          </div>
        )
      })}
      {draft && <i style={{ left: `${percent(draft.startMs)}%` }} />}
    </div>
  )
}
