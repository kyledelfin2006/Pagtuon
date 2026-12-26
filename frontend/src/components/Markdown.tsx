import type { ElementContent, Root, RootContent } from 'hast'
import ReactMarkdown from 'react-markdown'
import rehypeSanitize from 'rehype-sanitize'
import remarkGfm from 'remark-gfm'
import './Markdown.css'
import { sectionId } from './sections'

/** Everything, only what comes before the second section, or only the sections from there on, each one closed. */
type Part = 'all' | 'essentials' | 'details'

/**
 * Raw HTML in the text is ignored, because the plugin that would allow it is not installed. The sanitizer is
 * a second barrier that keeps only known-safe elements, attributes and link protocols. GitHub-flavoured Markdown adds tables.
 */
export function Markdown({ text, part = 'all' }: { text: string; part?: Part }) {
  return (
    <div className="markdown">
      <ReactMarkdown skipHtml remarkPlugins={[remarkGfm]} rehypePlugins={[rehypeSanitize, [keepPart, part]]}>
        {text}
      </ReactMarkdown>
    </div>
  )
}

const isSectionTitle = (node: RootContent) => node.type === 'element' && node.tagName === 'h2'

const textOf = (node: ElementContent): string =>
  node.type === 'text' ? node.value : node.type === 'element' ? node.children.map(textOf).join('') : ''

/** What stands between the lesson title and the first section (goals, what to know first) gets one box. */
function boxIntroduction(nodes: RootContent[]): RootContent[] {
  const start = nodes.findIndex((node) => node.type === 'element' && node.tagName === 'h1') + 1
  const end = nodes.findIndex(isSectionTitle)
  if (start === 0 || end === -1) return nodes
  const content = nodes.slice(start, end) as ElementContent[]
  if (!content.some((node) => node.type === 'element')) return nodes
  const box: ElementContent = { type: 'element', tagName: 'div', properties: { className: ['lesson-intro'] }, children: content }
  return [...nodes.slice(0, start), box, ...nodes.slice(end)]
}

/** Works on the parsed text, not the Markdown, because links in one section can be defined at the end of another. */
function keepPart(part: Part) {
  return (tree: Root) => {
    if (part === 'all') return
    for (const node of tree.children) {
      if (node.type === 'element' && node.tagName === 'h2') node.properties.id = sectionId(textOf(node))
    }
    const titles = tree.children.flatMap((node, index) => (isSectionTitle(node) ? [index] : []))
    const split = titles[1] ?? tree.children.length
    if (part === 'essentials') {
      tree.children = boxIntroduction(tree.children.slice(0, split))
      return
    }
    tree.children = titles.slice(1).map((start, index) => {
      const [title, ...content] = tree.children.slice(start, titles[index + 2]) as ElementContent[]
      const summary: ElementContent = { type: 'element', tagName: 'summary', properties: {}, children: [title!] }
      return { type: 'element', tagName: 'details', properties: {}, children: [summary, ...content] }
    })
  }
}
