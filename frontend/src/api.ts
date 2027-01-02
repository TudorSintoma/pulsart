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
  /** How often the client asked for changes. Can be more than revisionsIncluded. */
  revisionsUsed: number
  createdAt: string
}

export type Version = {
  id: number
  number: number
  fileName: string
  contentType: string
  sizeBytes: number
  createdAt: string
  /** Signed, so it stops working after a while. Ask for the version again to get a new one. */
  fileUrl: string
  /** Loudness from 0 to 100, for drawing the wave. Null if there is none. */
  waveform: number[] | null
}

export type ShareLink = { id: number; createdAt: string }

/** What a client may see through a private link. */
export type SharedCommission = NewCommission & {
  creativeName: string
  status: CommissionStatus
  revisionsUsed: number
  latestVersion: Pick<Version, 'number' | 'fileName' | 'createdAt' | 'fileUrl' | 'waveform'> | null
}

/** What a client can answer to a review. Also the last part of the address. */
export type Decision = 'approve' | 'request-changes'

export type Priority = 'LOW' | 'NORMAL' | 'HIGH'

export type NewComment = {
  authorName: string
  text: string
  /** In milliseconds. Null for artwork. */
  startMs: number | null
  /** Null if the comment is about one moment. */
  endMs: number | null
  /** A spot in the picture, in percent from the left and the top. Null without a pin. */
  pinX: number | null
  pinY: number | null
  priority: Priority
}

export type VersionComment = NewComment & { id: number; createdAt: string }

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

async function request<T>(
  path: string,
  body?: object | URLSearchParams,
  method = body ? 'POST' : 'GET',
): Promise<T> {
  const isForm = body instanceof URLSearchParams
  const response = await fetch(`/api${path}`, {
    method,
    headers: {
      ...(method !== 'GET' && { 'X-XSRF-TOKEN': csrfToken() }),
      ...(body && { 'Content-Type': isForm ? 'application/x-www-form-urlencoded' : 'application/json' }),
    },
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

export const commentsPath = (commissionId: number, versionNumber: number) =>
  `/commissions/${commissionId}/versions/${versionNumber}/comments`

export const sharedCommentsPath = (token: string, versionNumber: number) =>
  `/shared/${encodeURIComponent(token)}/versions/${versionNumber}/comments`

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
  signUpOptions: () => request<{ inviteRequired: boolean }>('/auth/signup'),
  signUp: (account: { email: string; displayName: string; password: string; inviteCode: string | null }) =>
    request<Account>('/auth/signup', account),
  login: (email: string, password: string) =>
    request<void>('/auth/login', new URLSearchParams({ email, password })),
  logout: () => request<void>('/auth/logout', {}),
  commissions: () => request<Commission[]>('/commissions'),
  createCommission: (commission: NewCommission) => request<Commission>('/commissions', commission),
  markReadyForReview: (commissionId: number) => request<void>(`/commissions/${commissionId}/ready-for-review`, {}),
  shareLinks: (commissionId: number) => request<ShareLink[]>(`/commissions/${commissionId}/share-links`),
  createShareLink: (commissionId: number) =>
    request<ShareLink & { token: string }>(`/commissions/${commissionId}/share-links`, {}),
  revokeShareLink: (commissionId: number, id: number) =>
    request<void>(`/commissions/${commissionId}/share-links/${id}`, undefined, 'DELETE'),
  versions: (commissionId: number) => request<Version[]>(`/commissions/${commissionId}/versions`),
  startUpload: (commissionId: number, file: { contentType: string; sizeBytes: number }) =>
    request<{ uploadUrl: string; fileKey: string }>(`/commissions/${commissionId}/versions/upload-url`, file),
  finishUpload: (
    commissionId: number,
    file: { fileKey: string; fileName: string; contentType: string; waveform: number[] | null },
  ) => request<Version>(`/commissions/${commissionId}/versions`, file),
  /** The address differs for the creative and the client, see commentsPath and sharedCommentsPath. */
  comments: (path: string) => request<VersionComment[]>(path),
  addComment: (path: string, comment: NewComment) => request<VersionComment>(path, comment),
  /** Works without an account: the secret in the link gives access. */
  shared: (token: string) => request<SharedCommission>(`/shared/${encodeURIComponent(token)}`),
  decide: (token: string, versionNumber: number, decision: Decision) =>
    request<void>(`/shared/${encodeURIComponent(token)}/versions/${versionNumber}/${decision}`, {}),
}
