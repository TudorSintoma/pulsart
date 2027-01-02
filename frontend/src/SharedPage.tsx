import { useCallback, useEffect, useState } from 'react'
import { api, ApiError, sharedCommentsPath, type SharedCommission } from './api'
import { STATUSES, TYPES } from './labels'
import { Logo } from './Logo'
import { MediaPlayer } from './MediaPlayer'
import { ReviewPanel } from './ReviewPanel'

/** What a client sees after opening a private link. No account involved. */
export function SharedPage({ token }: { token: string }) {
  const [commission, setCommission] = useState<SharedCommission | null>(null)
  const [error, setError] = useState<Error | null>(null)

  useEffect(() => {
    api.shared(token).then(setCommission, setError)
  }, [token])

  /** Keeps the version that is open, so a player or a half-written comment is never interrupted. */
  const refreshStatus = useCallback(async () => {
    const fresh = await api.shared(token)
    setCommission((current) => ({ ...fresh, latestVersion: current?.latestVersion ?? fresh.latestVersion }))
  }, [token])

  // The creative may have asked for a review while this tab was in the background
  useEffect(() => {
    const refresh = () => {
      refreshStatus().catch(() => {}) // the page still works with what it has
    }
    window.addEventListener('focus', refresh)
    return () => window.removeEventListener('focus', refresh)
  }, [refreshStatus])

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
            {commission.latestVersion && (
              <ReviewPanel
                token={token}
                commission={commission}
                versionNumber={commission.latestVersion.number}
                onDecided={refreshStatus}
              />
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
                <dt>Revisions used</dt>
                <dd>{commission.revisionsUsed} of {commission.revisionsIncluded}</dd>
              </div>
            </dl>
          </>
        )}
      </main>
    </>
  )
}
