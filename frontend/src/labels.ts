import type { CommissionStatus, CommissionType } from './api'

export const TYPES: Record<CommissionType, string> = { AUDIO: 'Audio', VIDEO: 'Video', ARTWORK: 'Artwork' }
export const STATUSES: Record<CommissionStatus, string> = {
  IN_PROGRESS: 'In progress',
  IN_REVIEW: 'In review',
  APPROVED: 'Approved',
}
