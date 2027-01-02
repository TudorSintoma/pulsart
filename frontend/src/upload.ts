import { api, type Commission, type CommissionType, type Version } from './api'
import { createWaveform } from './waveform'

/** File extension -> content type. The server checks the same rules again. */
export const ALLOWED_FILES: Record<CommissionType, Record<string, string>> = {
  AUDIO: { wav: 'audio/wav', mp3: 'audio/mpeg', flac: 'audio/flac' },
  VIDEO: { mp4: 'video/mp4' },
  ARTWORK: { png: 'image/png', jpg: 'image/jpeg', jpeg: 'image/jpeg' },
}

/** Asks for permission, sends the file straight to the storage, then saves it as a new version. */
export async function uploadVersion(
  commission: Commission,
  file: File,
  onProgress: (percent: number) => void,
  signal: AbortSignal,
): Promise<Version> {
  const extension = file.name.split('.').pop()!.toLowerCase()
  const contentType = ALLOWED_FILES[commission.type][extension]
  if (!contentType) {
    throw new Error(`Choose one of these files: ${Object.keys(ALLOWED_FILES[commission.type]).join(', ')}`)
  }
  const { uploadUrl, fileKey } = await api.startUpload(commission.id, { contentType, sizeBytes: file.size })
  // Measure the wave while the file is on its way, so nobody has to wait twice
  const waveform = commission.type === 'AUDIO' ? createWaveform(file) : null
  await sendFile(uploadUrl, file, contentType, onProgress, signal)
  return api.finishUpload(commission.id, {
    fileKey,
    fileName: file.name,
    contentType,
    waveform: await waveform,
  })
}

/** Uses XMLHttpRequest, because fetch cannot report upload progress. */
function sendFile(
  url: string,
  file: File,
  contentType: string,
  onProgress: (percent: number) => void,
  signal: AbortSignal,
): Promise<void> {
  return new Promise((resolve, reject) => {
    const failed = () => reject(new Error('The upload did not work. Please try again.'))
    if (signal.aborted) return failed()
    const xhr = new XMLHttpRequest()
    xhr.open('PUT', url)
    xhr.setRequestHeader('Content-Type', contentType)
    // Part of what the server signed: never replace a file that is already there
    xhr.setRequestHeader('If-None-Match', '*')
    xhr.upload.onprogress = (e) => onProgress(Math.round((e.loaded / e.total) * 100))
    xhr.onload = () => (xhr.status === 200 ? resolve() : failed())
    xhr.onerror = failed
    xhr.onabort = failed
    signal.addEventListener('abort', () => xhr.abort())
    xhr.send(file)
  })
}
