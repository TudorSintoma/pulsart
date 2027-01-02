import { useCallback, useEffect, useRef, useState, type ChangeEvent } from 'react'
import { api, type Commission, type Version } from './api'
import { MediaPlayer } from './MediaPlayer'
import { ALLOWED_FILES, uploadVersion } from './upload'

/** Upload, list and play the versions of one commission, and send the latest one to review. */
export function VersionsPanel({
  commission,
  onStatusChanged,
}: {
  commission: Commission
  onStatusChanged: () => Promise<void>
}) {
  const [versions, setVersions] = useState<Version[] | null>(null)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  // A number while a file is on its way, null otherwise
  const [percent, setPercent] = useState<number | null>(null)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState('')
  const upload = useRef<AbortController | null>(null)

  const load = useCallback(() => {
    api.versions(commission.id).then(setVersions, (e: Error) => setError(e.message))
  }, [commission.id])

  useEffect(() => {
    load()
    return () => upload.current?.abort()
  }, [load])

  async function chooseFile(event: ChangeEvent<HTMLInputElement>) {
    const input = event.currentTarget
    const file = input.files?.[0]
    if (!file) return
    const controller = new AbortController()
    upload.current = controller
    setError('')
    setPercent(0)
    try {
      const created = await uploadVersion(commission, file, setPercent, controller.signal)
      setVersions((current) => [created, ...(current ?? [])])
      setSelectedId(created.id)
    } catch (e) {
      if (!controller.signal.aborted) setError((e as Error).message)
    } finally {
      setPercent(null)
      input.value = '' // so the same file can be chosen again
    }
  }

  async function markReady() {
    setSending(true)
    setError('')
    try {
      await api.markReadyForReview(commission.id)
      await onStatusChanged()
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setSending(false)
    }
  }

  const selected = versions?.find((v) => v.id === selectedId) ?? versions?.[0]
  const extensions = Object.keys(ALLOWED_FILES[commission.type])

  return (
    <section className="versions" aria-label={`Versions of ${commission.title}`}>
      {selected && (
        <MediaPlayer
          key={selected.id}
          type={commission.type}
          version={selected}
          onExpired={load}
        />
      )}
      {versions?.length === 0 && <p>No versions yet. Upload the first one, and your client can open it with their link.</p>}
      {!!versions?.length && (
        <ul className="version-list">
          {versions.map((v) => (
            <li key={v.id}>
              <span><b>v{v.number}</b> {v.fileName}, {formatSize(v.sizeBytes)}, {new Date(v.createdAt).toLocaleString()}</span>
              <button className="link" aria-pressed={v.id === selected?.id} onClick={() => setSelectedId(v.id)}>
                {v.id === selected?.id ? 'Selected' : 'Show'}
              </button>
            </li>
          ))}
        </ul>
      )}
      {error && <p className="error" role="alert">{error}</p>}
      {!!versions?.length && commission.status === 'IN_PROGRESS' && (
        <div className="review">
          <p>Is v{versions[0].number} finished? Then {commission.clientName} can approve it or request changes.</p>
          <button className="primary" disabled={sending || percent !== null} onClick={markReady}>Ready for review</button>
        </div>
      )}
      {commission.status === 'IN_REVIEW' && <p>Waiting for {commission.clientName} to approve or request changes.</p>}
      {commission.status === 'APPROVED' && <p>{commission.clientName} approved this, so nothing can be uploaded any more.</p>}
      {(commission.status !== 'APPROVED' || percent !== null) && (
        <div className="upload">
          <label>
            Upload a new version ({extensions.join(', ')})
            <input
              type="file"
              accept={extensions.map((e) => `.${e}`).join(',')}
              disabled={percent !== null}
              onChange={chooseFile}
            />
          </label>
          {percent !== null && (
            <>
              <progress value={percent} max={100} aria-label="Upload progress" />
              <p>
                {percent < 100 ? `${percent}% uploaded. Keep this open.` : 'Saving...'}
                {percent < 100 && <button className="link" onClick={() => upload.current?.abort()}>Cancel</button>}
              </p>
            </>
          )}
        </div>
      )}
    </section>
  )
}

function formatSize(bytes: number): string {
  const mb = bytes / (1024 * 1024)
  return mb < 0.1 ? `${Math.ceil(bytes / 1024)} KB` : `${mb.toFixed(1)} MB`
}
