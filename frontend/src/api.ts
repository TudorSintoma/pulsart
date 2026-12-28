export type Account = { id: number; email: string; displayName: string }

export type CommissionType = 'AUDIO' | 'VIDEO' | 'ARTWORK'
export type CommissionStatus = 'IN_PROGRESS' | 'IN_REVIEW' | 'APPROVED'

export type NewCommission = {
  title: string
  clientName: string
  type: CommissionType
  revisionsIncluded: number
}

export type Commission = NewCommission & {
  id: number
  status: CommissionStatus
  createdAt: string
}

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

/** The backend sets this cookie; sending its value back proves the request came from our own page. */
function csrfToken(): string {
  const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)
  return match ? decodeURIComponent(match[1]) : ''
}

async function request<T>(path: string, body?: object | URLSearchParams): Promise<T> {
  const isForm = body instanceof URLSearchParams
  const response = await fetch(`/api${path}`, {
    method: body ? 'POST' : 'GET',
    headers: body
      ? {
          'X-XSRF-TOKEN': csrfToken(),
          'Content-Type': isForm ? 'application/x-www-form-urlencoded' : 'application/json',
        }
      : {},
    body: isForm ? body : body && JSON.stringify(body),
  })
  const text = await response.text()
  if (!response.ok) {
    throw new ApiError(response.status, readProblem(text))
  }
  return (text ? JSON.parse(text) : undefined) as T
}

function readProblem(text: string): string {
  try {
    return JSON.parse(text).detail ?? 'Something went wrong. Please try again.'
  } catch {
    return 'Something went wrong. Please try again.'
  }
}

export const api = {
  /** The signed-in account, or null for a visitor. */
  async me(): Promise<Account | null> {
    try {
      return await request<Account>('/auth/me')
    } catch (error) {
      if (error instanceof ApiError && error.status === 401) return null
      throw error
    }
  },
  signUp: (account: { email: string; displayName: string; password: string }) =>
    request<Account>('/auth/signup', account),
  login: (email: string, password: string) =>
    request<void>('/auth/login', new URLSearchParams({ email, password })),
  logout: () => request<void>('/auth/logout', {}),
  commissions: () => request<Commission[]>('/commissions'),
  createCommission: (commission: NewCommission) => request<Commission>('/commissions', commission),
}
