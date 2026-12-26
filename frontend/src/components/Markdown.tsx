import type { ElementContent, Root, RootContent } from 'hast'
import ReactMarkdown from 'react-markdown'
import rehypeSanitize from 'rehype-sanitize'
import remarkGfm from 'remark-gfm'
import './Markdown.css'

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

/** Works on the parsed text, not the Markdown, because links in one section can be defined at the end of another. */
function keepPart(part: Part) {
  return (tree: Root) => {
    if (part === 'all') return
    const titles = tree.children.flatMap((node, index) => (isSectionTitle(node) ? [index] : []))
    const split = titles[1] ?? tree.children.length
    if (part === 'essentials') {
      tree.children = tree.children.slice(0, split)
      return
    }
    tree.children = titles.slice(1).map((start, index) => {
      const [title, ...content] = tree.children.slice(start, titles[index + 2]) as ElementContent[]
      const summary: ElementContent = { type: 'element', tagName: 'summary', properties: {}, children: [title!] }
      return { type: 'element', tagName: 'details', properties: {}, children: [summary, ...content] }
    })
  }
}
