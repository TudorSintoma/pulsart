import { useEffect, useState, type FormEvent } from 'react'
import { api, ApiError, type Account } from './api'
import { Logo } from './Logo'

export function AuthPage({ onSignedIn }: { onSignedIn: (account: Account) => void }) {
  const [mode, setMode] = useState<'login' | 'signup'>('login')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [inviteRequired, setInviteRequired] = useState(false)
  const isSignUp = mode === 'signup'

  useEffect(() => {
    // If this fails, logging in still works, and the server checks the code anyway
    api.signUpOptions().then((options) => setInviteRequired(options.inviteRequired), () => {})
  }, [])

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const field = (name: string) => String(form.get(name) ?? '')
    setBusy(true)
    setError('')
    try {
      if (isSignUp) {
        await api.signUp({
          email: field('email'),
          displayName: field('displayName'),
          password: field('password'),
          inviteCode: inviteRequired ? field('inviteCode') : null,
        })
      }
      await api.login(field('email'), field('password'))
      const account = await api.me()
      if (!account) throw new Error('Your browser blocked the login cookie.')
      onSignedIn(account)
    } catch (e) {
      const wrongLogin = e instanceof ApiError && e.status === 401
      setError(wrongLogin ? 'Wrong email or password.' : (e as Error).message)
      setBusy(false)
    }
  }

  return (
    <main className="auth">
      <section className="pitch">
        <Logo />
        <h1>Feedback, right on the beat.</h1>
        <p>Share a mix or a cut. Your client marks the exact moment, no account needed.</p>
        <Waveform />
      </section>

      <form className="card" onSubmit={submit}>
        <h2>{isSignUp ? 'Create your studio' : 'Welcome back'}</h2>
        {isSignUp && (
          <label>
            Name
            <input name="displayName" autoComplete="name" maxLength={100} required />
          </label>
        )}
        <label>
          Email
          <input name="email" type="email" autoComplete="email" required />
        </label>
        <label>
          Password
          <input
            name="password"
            type="password"
            autoComplete={isSignUp ? 'new-password' : 'current-password'}
            minLength={isSignUp ? 10 : undefined}
            required
          />
          {isSignUp && <small>At least 10 characters</small>}
        </label>
        {isSignUp && inviteRequired && (
          <label>
            Invite code
            <input name="inviteCode" autoComplete="off" required />
            <small>Pulsart is in a private test. Ask the person who told you about it for the code.</small>
          </label>
        )}
        {error && <p className="error" role="alert">{error}</p>}
        <button className="primary" disabled={busy}>{isSignUp ? 'Create account' : 'Log in'}</button>
        <button
          type="button"
          className="link"
          onClick={() => {
            setMode(isSignUp ? 'login' : 'signup')
            setError('')
          }}
        >
          {isSignUp ? 'I already have an account' : 'New here? Create an account'}
        </button>
      </form>
    </main>
  )
}

const BARS = Array.from({ length: 56 }, (_, i) =>
  Math.round(14 + 40 * Math.abs(Math.sin(i * 0.55) * Math.cos(i * 0.17))),
)
const MARKED_BAR = 33

/** Decorative preview of a timed comment. */
function Waveform() {
  return (
    <figure className="waveform" aria-hidden="true">
      <figcaption style={{ left: `${(MARKED_BAR / BARS.length) * 100}%` }}>
        <b>1:42</b> Vocals too quiet here
      </figcaption>
      <div>
        {BARS.map((height, i) => (
          <i key={i} className={i === MARKED_BAR ? 'marked' : i < MARKED_BAR ? 'played' : ''} style={{ height }} />
        ))}
      </div>
    </figure>
  )
}
