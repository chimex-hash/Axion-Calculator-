export function triggerHaptic(enabled: boolean): void {
  if (!enabled || typeof navigator === 'undefined') return;
  if ('vibrate' in navigator && typeof navigator.vibrate === 'function') {
    try {
      navigator.vibrate(12);
    } catch {
      // Ignore on unsupported browsers
    }
  }
}
