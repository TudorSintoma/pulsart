import { useEffect, useState } from 'react'
import { api, ApiError, sharedCommentsPath, type SharedCommission } from './api'
import { STATUSES, TYPES } from './labels'
import { Logo } from './Logo'
import { MediaPlayer } from './MediaPlayer'

/** What a client sees after opening a private link. No account involved. */
export function SharedPage({ token }: { token: string }) {
  const [commission, setCommission] = useState<SharedCommission | null>(null)
  const [error, setError] = useState<Error | null>(null)

  useEffect(() => {
    api.shared(token).then(setCommission, setError)
  }, [token])

  const notAvailable = error instanceof ApiError && error.status === 404

  return (
    <>
      <header className="topbar"><Logo /></header>
      <main className="shared">
        {notAvailable && (
          <>
            <h1>This link is not available</h1>
            <p>It may be incomplete or switched off. Ask the person who sent it for a new one.</p>
          </>
        )}
        {error && !notAvailable && (
          <p className="error" role="alert">Pulsart is not reachable right now. Please reload in a moment.</p>
        )}
        {commission && (
          <>
            <p>{commission.creativeName} shared this with {commission.clientName}</p>
            <h1>{commission.title}</h1>
            {commission.latestVersion ? (
              <section className="shared-version">
                <p>Version {commission.latestVersion.number}, uploaded {new Date(commission.latestVersion.createdAt).toLocaleString()}</p>
                <MediaPlayer
                  key={commission.latestVersion.number}
                  type={commission.type}
                  version={commission.latestVersion}
                  commentsPath={sharedCommentsPath(token, commission.latestVersion.number)}
                  canComment
                  onExpired={() => api.shared(token).then(setCommission, setError)}
                />
              </section>
            ) : (
              <p>Nothing to play yet. Open this link again when {commission.creativeName} has uploaded a file.</p>
            )}
            <dl className="card">
              <div>
                <dt>Type</dt>
                <dd>{TYPES[commission.type]}</dd>
              </div>
              <div>
                <dt>Status</dt>
                <dd>{STATUSES[commission.status]}</dd>
              </div>
              <div>
                <dt>Revisions included</dt>
                <dd>{commission.revisionsIncluded}</dd>
              </div>
            </dl>
          </>
        )}
      </main>
    </>
  )
}
