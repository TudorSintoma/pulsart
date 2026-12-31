/** 102.4 -> "1:42" */
export function formatTime(seconds: number): string {
  const whole = Math.floor(seconds || 0)
  return `${Math.floor(whole / 60)}:${String(whole % 60).padStart(2, '0')}`
}

/** One moment: "1:42". A range: "1:42 to 1:50". */
export function formatMoment(startMs: number, endMs: number | null): string {
  const start = formatTime(startMs / 1000)
  return endMs === null ? start : `${start} to ${formatTime(endMs / 1000)}`
}
