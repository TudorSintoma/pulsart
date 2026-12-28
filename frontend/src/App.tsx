import { useEffect, useState } from 'react'
import { api, type Account } from './api'
import { AuthPage } from './AuthPage'
import { Dashboard } from './Dashboard'

export default function App() {
  // undefined while we do not know yet, null for a visitor
  const [account, setAccount] = useState<Account | null>()
  const [error, setError] = useState('')

  useEffect(() => {
    api.me().then(setAccount, () => setError('Pulsart is not reachable right now. Please reload in a moment.'))
  }, [])

  if (error) return <p className="error page-error" role="alert">{error}</p>
  if (account === undefined) return null
  if (account === null) return <AuthPage onSignedIn={setAccount} />
  return <Dashboard account={account} onSignedOut={() => setAccount(null)} />
}
