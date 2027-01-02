import { useCallback, useEffect, useState, type FormEvent } from 'react'
import {
  api,
  type Account,
  type Commission,
  type CommissionType,
} from './api'
import { CommentsPanel } from './CommentsPanel'
import { STATUSES, TYPES } from './labels'
import { Logo } from './Logo'
import { SharePanel } from './SharePanel'
import { VersionsPanel } from './VersionsPanel'

const PANELS = { versions: 'Versions', comments: 'Comments', share: 'Share' }
type Panel = keyof typeof PANELS

export function Dashboard({ account, onSignedOut }: { account: Account; onSignedOut: () => void }) {
  const [commissions, setCommissions] = useState<Commission[] | null>(null)
  const [open, setOpen] = useState<{ id: number; panel: Panel } | null>(null)
  const [creating, setCreating] = useState(false)
  const [error, setError] = useState('')

  const load = useCallback(async () => {
    await api.commissions().then(
      (loaded) => {
        setCommissions(loaded)
        setError('')
      },
      (e: Error) => setError(e.message),
    )
  }, [])

  // Load them now, and again whenever someone comes back to this tab: the client may have decided
  useEffect(() => {
    void load()
    window.addEventListener('focus', load)
    return () => window.removeEventListener('focus', load)
  }, [load])

  function logout() {
    api.logout().then(onSignedOut, (e: Error) => setError(e.message))
  }

  return (
    <>
      <header className="topbar">
        <Logo />
        <span>{account.displayName}</span>
        <button className="link" onClick={logout}>Log out</button>
      </header>

      <main className="dashboard">
        <div className="title-row">
          <h1>Commissions</h1>
          {!creating && <button className="primary" onClick={() => setCreating(true)}>New commission</button>}
        </div>
        {error && <p className="error" role="alert">{error}</p>}
        {creating && (
          <NewCommissionForm
            onCancel={() => setCreating(false)}
            onCreated={(created) => {
              setCommissions((current) => [created, ...(current ?? [])])
              setCreating(false)
            }}
          />
        )}

        {commissions?.length === 0 && !creating && (
          <p className="empty">Nothing here yet. Create a commission for your next mix, video or cover.</p>
        )}
        <ul className="commissions">
          {commissions?.map((c) => (
            <li key={c.id} className="card">
              <span className="type">{TYPES[c.type]}</span>
              <div className="commission-name">
                <h2>{c.title}</h2>
                <p>for {c.clientName}</p>
              </div>
              <span className="revisions">
                {c.revisionsUsed} of {c.revisionsIncluded} {c.revisionsIncluded === 1 ? 'revision' : 'revisions'} used
              </span>
              <span className={`status ${c.status.toLowerCase()}`}>{STATUSES[c.status]}</span>
              <div className="panel-buttons">
                {(Object.keys(PANELS) as Panel[]).map((panel) => {
                  const isOpen = open?.id === c.id && open.panel === panel
                  return (
                    <button
                      key={panel}
                      className="link"
                      aria-expanded={isOpen}
                      onClick={() => setOpen(isOpen ? null : { id: c.id, panel })}
                    >
                      {PANELS[panel]}
                    </button>
                  )
                })}
              </div>
              {open?.id === c.id && open.panel === 'versions' && <VersionsPanel commission={c} onStatusChanged={load} />}
              {open?.id === c.id && open.panel === 'comments' && <CommentsPanel commission={c} />}
              {open?.id === c.id && open.panel === 'share' && <SharePanel commission={c} />}
            </li>
          ))}
        </ul>
      </main>
    </>
  )
}

function NewCommissionForm({
  onCreated,
  onCancel,
}: {
  onCreated: (commission: Commission) => void
  onCancel: () => void
}) {
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true)
    setError('')
    try {
      onCreated(
        await api.createCommission({
          title: String(form.get('title')),
          clientName: String(form.get('clientName')),
          type: form.get('type') as CommissionType,
          revisionsIncluded: Number(form.get('revisionsIncluded')),
        }),
      )
    } catch (e) {
      setError((e as Error).message)
      setBusy(false)
    }
  }

  return (
    <form className="card new-commission" onSubmit={submit}>
      <label>
        Title
        <input name="title" maxLength={150} placeholder="Debut single mix" required autoFocus />
      </label>
      <label>
        Client
        <input name="clientName" maxLength={100} placeholder="Band or person" required />
      </label>
      <label>
        Type
        <select name="type">
          {Object.entries(TYPES).map(([value, label]) => (
            <option key={value} value={value}>{label}</option>
          ))}
        </select>
      </label>
      <label>
        Revisions included
        <input name="revisionsIncluded" type="number" min={0} max={50} defaultValue={3} required />
      </label>
      {error && <p className="error" role="alert">{error}</p>}
      <div className="actions">
        <button className="primary" disabled={busy}>Create</button>
        <button type="button" className="link" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  )
}
