import { describe, expect, it } from 'vitest'
import { isTrustedElementMessage } from '../lib/previewMessage'

describe('preview message validation', () => {
  const message = { type: 'element-selected', projectId: 'p1', versionId: 'v1', componentId: 'card' }

  it('rejects wrong origin and version', () => {
    expect(isTrustedElementMessage(message, 'https://preview.test', 'https://console.test', 'p1', 'v1')).toBe(false)
    expect(isTrustedElementMessage(message, 'https://preview.test', 'https://preview.test', 'p1', 'v2')).toBe(false)
  })

  it('accepts matching source, project and version', () => {
    expect(isTrustedElementMessage(message, 'https://preview.test', 'https://preview.test', 'p1', 'v1')).toBe(true)
  })
})
