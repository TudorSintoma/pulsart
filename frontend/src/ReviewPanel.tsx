import { useState } from 'react'
import { api, type Decision, type SharedCommission } from './api'

/** Where a client approves the latest version or asks for changes. */
export function ReviewPanel({
  token,
  commission,
  versionNumber,
  onDecided,
}: {
  token: string
  commission: SharedCommission
  /** The version the client is looking at. The server refuses if there is a newer one. */
  versionNumber: number
  onDecided: () => Promise<void>
}) {
  // Both choices have consequences, so the first click only explains them
  const [choice, setChoice] = useState<Decision | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const { creativeName, revisionsIncluded, revisionsUsed } = commission

  function choose(newChoice: Decision | null) {
    setChoice(newChoice)
    setError('')
  }

  async function confirm(decision: Decision) {
    setBusy(true)
    setError('')
    try {
      await api.decide(token, versionNumber, decision)
      await onDecided()
      setChoice(null)
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setBusy(false)
    }
  }

  if (commission.status === 'APPROVED') {
    return <section className="card review" aria-label="Review"><p>Version {versionNumber} is approved. All done!</p></section>
  }
  if (commission.status === 'IN_PROGRESS') {
    return (
      <section className="card review" aria-label="Review">
        <p>{creativeName} is still working on this. You can already comment, and approve it once it is ready for review.</p>
      </section>
    )
  }
  return (
    <section className="card review" aria-label="Review">
      {choice === null && (
        <>
          <p>Version {versionNumber} is ready for your review.</p>
          <div className="actions">
            <button className="primary" onClick={() => choose('approve')}>Approve</button>
            <button className="link" onClick={() => choose('request-changes')}>Request changes</button>
          </div>
        </>
      )}
      {choice === 'approve' && (
        <p>Approve version {versionNumber}? This is final: {creativeName} cannot upload a new version after it.</p>
      )}
      {choice === 'request-changes' && (
        <p>
          {revisionsUsed < revisionsIncluded
            ? `This uses revision ${revisionsUsed + 1} of ${revisionsIncluded}.`
            : `No included revisions are left, so this is an extra one. Ask ${creativeName} first if it costs more.`}
          {' '}Please write your comments before you send this.
        </p>
      )}
      {error && <p className="error" role="alert">{error}</p>}
      {choice !== null && (
        <div className="actions">
          <button className="primary" disabled={busy} onClick={() => confirm(choice)}>
            {choice === 'approve' ? 'Yes, approve' : 'Yes, request changes'}
          </button>
          <button className="link" disabled={busy} onClick={() => choose(null)}>Cancel</button>
        </div>
      )}
    </section>
  )
}
