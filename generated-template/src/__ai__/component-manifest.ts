export interface ComponentManifestEntry {
  file: string
  exportName: string
  selector: string
  editableFields: string[]
}

export const componentManifest: Record<string, ComponentManifestEntry> = {
  'app-root': {
    file: 'src/App.vue',
    exportName: 'default',
    selector: '[data-ai-component="app-root"]',
    editableFields: ['class', 'text'],
  },
}
