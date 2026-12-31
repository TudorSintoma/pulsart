import { useState, type FormEvent } from 'react'
import type { NewComment } from './api'
import { formatMoment, formatTime } from './formatTime'
import type { Draft } from './Markers'

const NAME_KEY = 'pulsart-name'

/** Where a new comment gets its time from. Artwork has none. */
export type CommentTime = {
  nowMs: number
  draft: Draft | null
  onDraftChange: (draft: Draft | null) => void
  onPause: () => void
}

/** Lets a client write a comment. They have no account, so they type their name once. */
export function CommentForm({
  time,
  onAdd,
}: {
  time?: CommentTime
  onAdd: (comment: NewComment) => Promise<void>
}) {
  const [authorName, setAuthorName] = useState(readName)
  const [text, setText] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  // Until someone starts writing, the comment follows the music
  const moment = time && (time.draft ?? { startMs: time.nowMs, endMs: null })

  /**
   * The first letter holds the moment. An empty box lets go of it, so it can never be an old one.
   * A section stays, because someone selected it on purpose.
   */
  function changeText(newText: string) {
    setText(newText)
    if (!time || time.draft?.endMs) return
    if (!newText) time.onDraftChange(null)
    else if (!time.draft) time.onDraftChange({ startMs: time.nowMs, endMs: null })
  }

  function removeSection() {
    // Someone who is writing keeps a moment: where the section started
    if (time?.draft) time.onDraftChange(text ? { ...time.draft, endMs: null } : null)
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      await onAdd({ authorName, text, startMs: moment?.startMs ?? null, endMs: moment?.endMs ?? null })
      saveName(authorName)
      setText('')
      time?.onDraftChange(null)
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
        {moment ? `Comment ${moment.endMs === null ? 'at' : 'on'} ${formatMoment(moment.startMs, moment.endMs)}` : 'Comment'}
        <textarea name="text" required maxLength={2000} rows={3} value={text} onFocus={time?.onPause}
          onChange={(e) => changeText(e.currentTarget.value)} />
      </label>
      {time?.draft && time.draft.endMs !== null && (
        <button type="button" className="link" onClick={removeSection}>Remove section</button>
      )}
      {time?.draft?.endMs === null && Math.abs(time.nowMs - time.draft.startMs) >= 1000 && (
        <button type="button" className="link" onClick={() => time.onDraftChange({ startMs: time.nowMs, endMs: null })}>
          Move to {formatTime(time.nowMs / 1000)}
        </button>
      )}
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
