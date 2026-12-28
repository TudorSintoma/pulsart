import { useEffect, useState } from 'react'
import { api, type Commission, type ShareLink } from './api'

/** Create, copy and switch off the private links of one commission. */
export function SharePanel({ commission }: { commission: Commission }) {
  const [links, setLinks] = useState<ShareLink[] | null>(null)
  // The full address exists only here, right after creating it. The server keeps just a hash.
  const [created, setCreated] = useState<{ id: number; url: string } | null>(null)
  const [copied, setCopied] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    api.shareLinks(commission.id).then(setLinks, (e: Error) => setError(e.message))
  }, [commission.id])

  async function run(action: () => Promise<void>) {
    setBusy(true)
    setError('')
    try {
      await action()
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setBusy(false)
    }
  }

  const create = () =>
    run(async () => {
      const { token, ...link } = await api.createShareLink(commission.id)
      setCreated({ id: link.id, url: `${window.location.origin}/s/${token}` })
      setCopied(false)
      setLinks((current) => [link, ...(current ?? [])])
    })

  const revoke = (id: number) =>
    run(async () => {
      await api.revokeShareLink(commission.id, id)
      setLinks((current) => current?.filter((link) => link.id !== id) ?? null)
      setCreated((current) => (current?.id === id ? null : current))
    })

  async function copy(url: string) {
    try {
      await navigator.clipboard.writeText(url)
      setCopied(true)
    } catch {
      setError('Copying did not work. Select the link and copy it yourself.')
    }
  }

  return (
    <section className="share" aria-label={`Private links for ${commission.title}`}>
      <p>Anyone with a private link can see this commission. They don't need an account.</p>
      {created && (
        <div className="new-link">
          <label>
            New link. Copy it now, because it can't be shown again.
            <input name="newLink" readOnly value={created.url} onFocus={(e) => e.currentTarget.select()} />
          </label>
          <button className="primary" onClick={() => copy(created.url)}>{copied ? 'Copied' : 'Copy link'}</button>
        </div>
      )}
      {error && <p className="error" role="alert">{error}</p>}
      {!!links?.length && (
        <ul>
          {links.map((link) => (
            <li key={link.id}>
              <span>
                {link.id === created?.id ? 'New link, created' : 'Link created'}{' '}
                {new Date(link.createdAt).toLocaleString()}
              </span>
              <button className="link" disabled={busy} onClick={() => revoke(link.id)}>Switch off</button>
            </li>
          ))}
        </ul>
      )}
      {links && (
        <button className={created ? 'link' : 'primary'} disabled={busy} onClick={create}>
          {links.length ? 'Create another link' : 'Create private link'}
        </button>
      )}
    </section>
  )
}
