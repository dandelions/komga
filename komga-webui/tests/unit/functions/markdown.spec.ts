import {renderMarkdownDocument, sanitizeMarkdownHtml} from '@/functions/markdown'

describe('Markdown reader sanitization', () => {
  test('renders common Markdown blocks', () => {
    const html = renderMarkdownDocument('# Heading\n\n**bold** and `code`')

    expect(html).toContain('<h1>Heading</h1>')
    expect(html).toContain('<strong>bold</strong>')
    expect(html).toContain('<code>code</code>')
  })

  test('removes scripts, event handlers, and unsafe URL schemes', () => {
    const html = sanitizeMarkdownHtml('<script>alert(1)</script><img src=x onerror=alert(1)><a href="javascript:alert(2)">link</a>')

    expect(html).not.toContain('<script')
    expect(html).not.toContain('onerror')
    expect(html).not.toContain('javascript:')
    expect(html).toContain('<img')
    expect(html).toContain('<a rel="noopener noreferrer">link</a>')
  })
})
