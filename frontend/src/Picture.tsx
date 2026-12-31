import type { KeyboardEvent, MouseEvent, ReactNode, Ref } from 'react'
import type { VersionComment } from './api'
import type { Pin } from './useDraft'

export type PictureSize = { width: number; height: number }

/** An image or video with pins on top. */
export function Picture({
  ref,
  size,
  maxWidth,
  comments,
  selectedId,
  draftPin,
  onSelect,
  onPlace,
  children,
}: {
  ref: Ref<HTMLDivElement>
  /** Null until the file is loaded. */
  size: PictureSize | null
  /** So a small image is not stretched. In pixels. */
  maxWidth?: number
  /** All of them, because their place in the list is their number. */
  comments: { comment: VersionComment; isVisible: boolean }[]
  selectedId: number | null
  draftPin: Pin | null
  onSelect: (comment: VersionComment) => void
  /** Only while a click should place the pin. */
  onPlace?: (pin: Pin) => void
  children: ReactNode
}) {
  function place(event: MouseEvent<HTMLButtonElement>) {
    // Pressing Enter is a click without a position. Start in the middle, the arrow keys do the rest.
    if (event.detail === 0) return onPlace?.({ x: 50, y: 50 })
    const box = event.currentTarget.getBoundingClientRect()
    onPlace?.({
      x: toPercent((event.clientX - box.left) / box.width),
      y: toPercent((event.clientY - box.top) / box.height),
    })
  }

  // The box is exactly as big as the picture, without black bars. Otherwise a pin would
  // land somewhere else on another screen.
  const width = size && `min(100%, 70vh * ${size.width / size.height}${maxWidth ? `, ${maxWidth}px` : ''})`
  return (
    <div ref={ref} className="picture" style={width ? { width } : undefined}>
      {children}
      {onPlace && <button type="button" className="place-pin" aria-label="Place the pin" onClick={place} />}
      {comments.map(({ comment, isVisible }, i) =>
        isVisible && comment.pinX !== null && comment.pinY !== null ? (
          <button
            key={comment.id}
            type="button"
            className={comment.id === selectedId ? 'pin selected' : 'pin'}
            style={{ left: `${comment.pinX}%`, top: `${comment.pinY}%` }}
            title={comment.text}
            aria-label={`Pin of comment ${i + 1}`}
            onClick={() => onSelect(comment)}
          >
            {i + 1}
          </button>
        ) : null,
      )}
      {draftPin && <DraftPin pin={draftPin} onMove={onPlace} />}
    </div>
  )
}

function DraftPin({ pin, onMove }: { pin: Pin; onMove?: (pin: Pin) => void }) {
  function handleKey(event: KeyboardEvent) {
    const step = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }[event.key]
    if (!step || !onMove) return
    event.preventDefault()
    onMove({ x: toPercent((pin.x + step[0]) / 100), y: toPercent((pin.y + step[1]) / 100) })
  }

  return (
    <button
      type="button"
      className="pin draft"
      style={{ left: `${pin.x}%`, top: `${pin.y}%` }}
      aria-label="Your new pin. Move it with the arrow keys."
      onKeyDown={handleKey}
    />
  )
}

/** 0.30256 -> 30.26, and never outside the picture. */
function toPercent(fraction: number): number {
  return Math.min(100, Math.max(0, Math.round(fraction * 10000) / 100))
}
