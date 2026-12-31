/** 102.4 -> "1:42" */
export function formatTime(seconds: number): string {
  const whole = Math.floor(seconds || 0)
  return `${Math.floor(whole / 60)}:${String(whole % 60).padStart(2, '0')}`
}
