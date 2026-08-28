export function isTrustedElementMessage(message: unknown, origin: string, expectedOrigin: string, projectId: string, versionId: string): boolean {
  if (origin !== expectedOrigin || typeof message !== 'object' || message === null) return false
  const value = message as Record<string, unknown>
  return value.type === 'element-selected' && value.projectId === projectId && value.versionId === versionId
}
