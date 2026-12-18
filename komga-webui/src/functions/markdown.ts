import {marked} from 'marked'

const ALLOWED_TAGS = new Set([
  'a', 'blockquote', 'br', 'code', 'del', 'em', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6',
  'hr', 'img', 'li', 'ol', 'p', 'pre', 's', 'strong', 'table', 'tbody', 'td', 'th',
  'thead', 'tr', 'ul',
])

const VOID_TAGS = new Set(['br', 'hr', 'img'])
const ALLOWED_SCHEMES = new Set(['http:', 'https:', 'mailto:'])

function sanitizeUrl(value: string): string | undefined {
  const trimmed = value.trim()
  if (!trimmed || /[\u0000-\u0020]/.test(trimmed)) return undefined
  if (trimmed.startsWith('#') || trimmed.startsWith('/') || trimmed.startsWith('./') || trimmed.startsWith('../')) return trimmed
  try {
    const parsed = new URL(trimmed, 'https://komga.invalid')
    return ALLOWED_SCHEMES.has(parsed.protocol) ? trimmed : undefined
  } catch (_) {
    return undefined
  }
}

function sanitizeAttributes(tag: string, rawAttributes: string): string {
  const allowed = tag === 'a'
    ? new Set(['href', 'title'])
    : tag === 'img'
      ? new Set(['src', 'alt', 'title', 'width', 'height'])
      : new Set<string>()
  const attributes: string[] = []
  const expression = /([^\s=/>]+)(?:\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+)))?/g
  let match: RegExpExecArray | null
  while ((match = expression.exec(rawAttributes))) {
    const name = match[1].toLowerCase()
    if (!allowed.has(name)) continue
    let value = match[2] ?? match[3] ?? match[4] ?? ''
    if (name === 'href' || name === 'src') {
      const safe = sanitizeUrl(value)
      if (!safe) continue
      value = safe
    }
    attributes.push(`${name}="${value.replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;')}"`)
  }
  if (tag === 'a') attributes.push('rel="noopener noreferrer"')
  return attributes.length ? ` ${attributes.join(' ')}` : ''
}

export function sanitizeMarkdownHtml(html: string): string {
  return html.replace(/<!--[\s\S]*?-->|<![^>]*>|<\/?([a-zA-Z][\w:-]*)([^>]*)>/g, (token, rawTag: string, rawAttributes: string) => {
    if (!rawTag) return ''
    const tag = rawTag.toLowerCase()
    if (!ALLOWED_TAGS.has(tag)) return ''
    const closing = /^<\//.test(token)
    if (closing) return VOID_TAGS.has(tag) ? '' : `</${tag}>`
    const attributes = sanitizeAttributes(tag, rawAttributes || '')
    return `<${tag}${attributes}${VOID_TAGS.has(tag) ? ' />' : '>'}`
  })
}

export function renderMarkdownDocument(source: string): string {
  const rendered = marked.parse(source || '')
  return sanitizeMarkdownHtml(typeof rendered === 'string' ? rendered : '')
}
