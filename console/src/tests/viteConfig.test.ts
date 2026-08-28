import { describe, expect, it } from 'vitest'
import viteConfig from '../../vite.config'

describe('Vite development server configuration', () => {
  it('proxies API requests to the backend service', () => {
    const config = viteConfig as {
      server?: {
        proxy?: Record<string, { target?: string }>
      }
    }

    expect(config.server?.proxy?.['/api']?.target).toBe('http://127.0.0.1:8080')
  })
})
