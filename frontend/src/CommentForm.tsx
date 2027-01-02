import { useState, type FormEvent } from 'react'
import type { NewComment, Priority } from './api'
import { formatMoment, formatTime } from './formatTime'
import { PRIORITIES } from './labels'
import type { Draft } from './useDraft'

const NAME_KEY = 'pulsart-name'

/** Lets a client write a comment. They have no account, so they type their name once. */
export function CommentForm({
  draft,
  nowMs,
  onWrite,
  onAdd,
}: {
  draft: Draft
  /** The position of the player. Null for artwork, which has no time. */
  nowMs: number | null
  /** Called when someone clicks into the text box. */
  onWrite?: () => void
  onAdd: (comment: NewComment) => Promise<void>
}) {
  const [authorName, setAuthorName] = useState(readName)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      await onAdd({
        authorName,
        text: draft.text,
        startMs: draft.startMs,
        endMs: draft.endMs,
        pinX: draft.pin?.x ?? null,
        pinY: draft.pin?.y ?? null,
        priority: draft.priority,
      })
      saveName(authorName)
      draft.clear()
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="comment-form" onSubmit={submit}>
      <label>
        Your name
        <input name="authorName" required maxLength={100} autoComplete="name" value={authorName}
          onChange={(e) => setAuthorName(e.currentTarget.value)} />
      </label>
      <label>
        {draft.startMs === null ? 'Comment' : `Comment ${draft.endMs === null ? 'at' : 'on'} ${formatMoment(draft.startMs, draft.endMs)}`}
        <textarea name="text" required maxLength={2000} rows={3} value={draft.text} onFocus={onWrite}
          onChange={(e) => draft.setText(e.currentTarget.value)} />
      </label>
      {draft.section && (
        <button type="button" className="link" onClick={draft.removeSection}>Remove section</button>
      )}
      {!draft.section && draft.momentMs !== null && nowMs !== null && Math.abs(nowMs - draft.momentMs) >= 1000 && (
        <button type="button" className="link" onClick={draft.moveToNow}>Move to {formatTime(nowMs / 1000)}</button>
      )}
      <label>
        Priority
        <select name="priority" value={draft.priority} onChange={(e) => draft.setPriority(e.currentTarget.value as Priority)}>
          {Object.entries(PRIORITIES).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
      </label>
      {error && <p className="error" role="alert">{error}</p>}
      <button className="primary" disabled={busy}>{busy ? 'Sending...' : 'Send comment'}</button>
    </form>
  )
}

// Some private windows block localStorage. Then they simply type their name again.
function readName(): string {
  try {
    return localStorage.getItem(NAME_KEY) ?? ''
  } catch {
    return ''
  }
}

function saveName(name: string) {
  try {
    localStorage.setItem(NAME_KEY, name)
  } catch {
    // Not important enough to bother anyone with
  }
}
