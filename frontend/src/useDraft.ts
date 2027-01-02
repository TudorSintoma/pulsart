import { useState } from 'react'
import type { Priority } from './api'
import type { Section } from './SectionSelector'

/** In percent from the left and the top of the picture. */
export type Pin = { x: number; y: number }

/** A comment that someone is still writing. */
type DraftState = {
  text: string
  /** Held while there is text or a pin. Empty otherwise, so an old moment never gets a new comment. */
  momentMs: number | null
  /** Selected on purpose, so it stays until it is removed. Goes before the moment. */
  section: Section | null
  pin: Pin | null
  priority: Priority
}

const EMPTY: DraftState = { text: '', momentMs: null, section: null, pin: null, priority: 'NORMAL' }

/** The rules for a half-written comment. nowMs is the position of the player, or null for artwork. */
export function useDraft(nowMs: number | null) {
  const [draft, setDraft] = useState(EMPTY)

  function change(changes: Partial<DraftState>) {
    setDraft((current) => {
      const next = { ...current, ...changes }
      if (next.section) return next
      const holding = next.text !== '' || next.pin !== null
      return { ...next, momentMs: holding ? (next.momentMs ?? nowMs) : null }
    })
  }

  return {
    ...draft,
    /** Until someone starts, the comment follows the player. */
    startMs: draft.section?.startMs ?? draft.momentMs ?? nowMs,
    endMs: draft.section?.endMs ?? null,
    isHeld: draft.section !== null || draft.momentMs !== null,
    setText: (text: string) => change({ text }),
    setSection: (section: Section | null) => change({ section }),
    setPin: (pin: Pin | null) => change({ pin }),
    setPriority: (priority: Priority) => change({ priority }),
    /** Someone who is writing keeps a moment: where the section started. */
    removeSection: () => change({ section: null, momentMs: draft.section?.startMs ?? null }),
    moveToNow: () => change({ momentMs: nowMs }),
    clear: () => setDraft(EMPTY),
  }
}

export type Draft = ReturnType<typeof useDraft>
