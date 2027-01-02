import { useEffect, useRef, useState } from 'react'
import type { Priority, VersionComment } from './api'
import { formatMoment } from './formatTime'
import { PRIORITIES } from './labels'

/** Most important first. */
const PRIORITY_ORDER: Record<Priority, number> = { HIGH: 0, NORMAL: 1, LOW: 2 }

/** All comments of one version. The numbers are the same as on the markers. */
export function CommentList({
  comments,
  selectedId = null,
  onSelect,
}: {
  comments: VersionComment[]
  selectedId?: number | null
  /** Left out when there is nothing to show. */
  onSelect?: (comment: VersionComment) => void
}) {
  const selected = useRef<HTMLLIElement>(null)
  const clickedId = useRef<number | null>(null)
  const [byPriority, setByPriority] = useState(false)

  // After clicking a marker or a pin, make sure its comment can be read. Someone who clicked
  // in this list has already read it, and wants to see the picture instead.
  useEffect(() => {
    if (clickedId.current !== selectedId) selected.current?.scrollIntoView({ block: 'nearest' })
    clickedId.current = null
  }, [selectedId])

  if (!comments.length) return null

  // Number them before sorting, so they keep matching the markers and pins
  const rows = comments.map((comment, i) => ({ comment, number: i + 1 }))
  // Comments with the same priority stay in the order they came in
  if (byPriority) rows.sort((a, b) => PRIORITY_ORDER[a.comment.priority] - PRIORITY_ORDER[b.comment.priority])

  return (
    <>
      {comments.length > 1 && (
        <div className="comment-order" role="group" aria-label="Order of the comments">
          <button type="button" className="link" aria-pressed={!byPriority} onClick={() => setByPriority(false)}>
            {comments[0].startMs === null ? 'Oldest first' : 'By time'}
          </button>
          <button type="button" className="link" aria-pressed={byPriority} onClick={() => setByPriority(true)}>By priority</button>
        </div>
      )}
      <ol className="comments">
        {rows.map(({ comment, number }) => {
          const isSelected = comment.id === selectedId
          return (
            <li key={comment.id} ref={isSelected ? selected : undefined} className={isSelected ? 'selected' : undefined}>
              <span className="number" aria-hidden="true">{number}</span>
              <div>
                <p className="about">
                  {(comment.startMs !== null || comment.pinX !== null) && (
                    <button className="link" disabled={!onSelect} onClick={() => {
                      clickedId.current = comment.id
                      onSelect?.(comment)
                    }}>
                      {comment.startMs === null ? 'Show pin' : formatMoment(comment.startMs, comment.endMs)}
                      {comment.startMs !== null && comment.pinX !== null && ', with pin'}
                    </button>
                  )}
                  <b>{comment.authorName}</b> {new Date(comment.createdAt).toLocaleString()}
                  {comment.priority !== 'NORMAL' && (
                    <span className={`priority ${comment.priority.toLowerCase()}`}>{PRIORITIES[comment.priority]} priority</span>
                  )}
                </p>
                <p className="text">{comment.text}</p>
              </div>
            </li>
          )
        })}
      </ol>
    </>
  )
}
