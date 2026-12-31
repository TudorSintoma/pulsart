/** How many bars the wave has, however long the song is. */
const BARS = 400

/** Bigger files would need too much memory in the browser. They get a timeline without a wave. */
const MAX_BYTES = 200 * 1024 * 1024

/**
 * Measures how loud each part of an audio file is: 400 numbers from 0 (silence) to 100 (loudest part).
 * Returns null if the browser cannot read the file, because the upload works without a wave too.
 */
export async function createWaveform(file: File): Promise<number[] | null> {
  if (file.size > MAX_BYTES) return null
  try {
    // 8000 measurements per second is plenty for drawing, and saves a lot of memory
    const context = new OfflineAudioContext(1, 1, 8000)
    const audio = await context.decodeAudioData(await file.arrayBuffer())
    return toBars(audio.getChannelData(0))
  } catch {
    return null
  }
}

function toBars(samples: Float32Array): number[] {
  const loudness: number[] = []
  for (let bar = 0; bar < BARS; bar++) {
    const start = Math.floor((bar * samples.length) / BARS)
    const end = Math.floor(((bar + 1) * samples.length) / BARS)
    let sum = 0
    for (let i = start; i < end; i++) sum += samples[i] * samples[i]
    // The average loudness shows verses and choruses better than the highest peak
    loudness.push(Math.sqrt(sum / Math.max(1, end - start)))
  }
  const loudest = Math.max(...loudness)
  return loudness.map((value) => (loudest === 0 ? 0 : Math.round((value / loudest) * 100)))
}
