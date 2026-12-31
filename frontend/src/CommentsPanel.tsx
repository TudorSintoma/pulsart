import { useCallback, useEffect, useState } from 'react'
import { api, commentsPath, type Commission, type Version } from './api'
import { MediaPlayer } from './MediaPlayer'

/** Everything the client said about one version, next to a player to check it with. */
export function CommentsPanel({ commission }: { commission: Commission }) {
  const [versions, setVersions] = useState<Version[] | null>(null)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [error, setError] = useState('')

  const load = useCallback(() => {
    api.versions(commission.id).then(setVersions, (e: Error) => setError(e.message))
  }, [commission.id])

  useEffect(load, [load])

  // The latest one, until another is chosen
  const selected = versions?.find((v) => v.id === selectedId) ?? versions?.[0]

  return (
    <section className="comments-panel" aria-label={`Comments on ${commission.title}`}>
      {error && <p className="error" role="alert">{error}</p>}
      {versions?.length === 0 && <p>Nothing to comment on yet. Upload the first version under Versions.</p>}
      {versions && versions.length > 1 && (
        <div className="version-picker" role="group" aria-label="Comments on version">
          {versions.map((v) => (
            <button key={v.id} className="link" aria-pressed={v.id === selected?.id} onClick={() => setSelectedId(v.id)}>
              v{v.number}
            </button>
          ))}
        </div>
      )}
      {selected && (
        <MediaPlayer
          key={selected.id}
          type={commission.type}
          version={selected}
          commentsPath={commentsPath(commission.id, selected.number)}
          onExpired={load}
        />
      )}
    </section>
  )
}
