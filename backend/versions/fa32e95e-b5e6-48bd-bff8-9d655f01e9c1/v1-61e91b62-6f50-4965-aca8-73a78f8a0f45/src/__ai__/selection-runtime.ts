export interface ElementSelectedMessage {
  type: 'element-selected'
  projectId: string
  versionId: string
  route: string
  componentId: string
  domPath: string
  elementTag: string
  visibleText: string
  attributes: Record<string, string>
  boundingRect: { x: number; y: number; width: number; height: number }
}

const outline = document.createElement('div')
outline.style.cssText = 'position:fixed;pointer-events:none;border:2px solid #6366f1;z-index:2147483647;display:none;'
document.documentElement.appendChild(outline)

function componentElement(target: EventTarget | null): HTMLElement | null {
  return target instanceof HTMLElement ? target.closest<HTMLElement>('[data-ai-component]') : null
}

document.addEventListener('pointerover', (event) => {
  const element = componentElement(event.target)
  if (!element) return
  const rect = element.getBoundingClientRect()
  outline.style.display = 'block'
  outline.style.left = `${rect.left}px`
  outline.style.top = `${rect.top}px`
  outline.style.width = `${rect.width}px`
  outline.style.height = `${rect.height}px`
})

document.addEventListener('click', (event) => {
  const element = componentElement(event.target)
  if (!element) return
  event.preventDefault()
  event.stopPropagation()
  const rect = element.getBoundingClientRect()
  const message: ElementSelectedMessage = {
    type: 'element-selected',
    projectId: document.body.dataset.projectId ?? '',
    versionId: document.body.dataset.versionId ?? '',
    route: window.location.pathname,
    componentId: element.dataset.aiComponent ?? '',
    domPath: element.tagName.toLowerCase(),
    elementTag: element.tagName.toLowerCase(),
    visibleText: element.innerText,
    attributes: Object.fromEntries(Array.from(element.attributes).map((attribute) => [attribute.name, attribute.value])),
    boundingRect: { x: rect.x, y: rect.y, width: rect.width, height: rect.height },
  }
  window.parent.postMessage(message, window.location.origin)
})
