import { useEffect, useRef } from 'react'
import type { VersionComment } from './api'
import { formatMoment } from './formatTime'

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

  // After clicking a marker or a pin, make sure its comment can be read. Someone who clicked
  // in this list has already read it, and wants to see the picture instead.
  useEffect(() => {
    if (clickedId.current !== selectedId) selected.current?.scrollIntoView({ block: 'nearest' })
    clickedId.current = null
  }, [selectedId])

  if (!comments.length) return null
  return (
    <ol className="comments">
      {comments.map((comment, i) => {
        const isSelected = comment.id === selectedId
        return (
          <li key={comment.id} ref={isSelected ? selected : undefined} className={isSelected ? 'selected' : undefined}>
            <span className="number" aria-hidden="true">{i + 1}</span>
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
              </p>
              <p className="text">{comment.text}</p>
            </div>
          </li>
        )
      })}
    </ol>
  )
}
