import ReactMarkdown from 'react-markdown'
import rehypeSanitize from 'rehype-sanitize'
import remarkGfm from 'remark-gfm'

/**
 * Raw HTML in the text is ignored, because the plugin that would allow it is not installed. The sanitizer is
 * a second barrier that keeps only known-safe elements, attributes and link protocols. GitHub-flavoured Markdown adds tables.
 */
export function Markdown({ text }: { text: string }) {
  return (
    <div className="markdown">
      <ReactMarkdown skipHtml remarkPlugins={[remarkGfm]} rehypePlugins={[rehypeSanitize]}>
        {text}
      </ReactMarkdown>
    </div>
  )
}
