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
  /** Left out when there is no time to jump to. */
  onSelect?: (comment: VersionComment) => void
}) {
  const selected = useRef<HTMLLIElement>(null)

  // After clicking a marker, make sure its comment can be read
  useEffect(() => {
    selected.current?.scrollIntoView({ block: 'nearest' })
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
                {comment.startMs !== null && (
                  <button className="link" disabled={!onSelect} onClick={() => onSelect?.(comment)}>
                    {formatMoment(comment.startMs, comment.endMs)}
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
