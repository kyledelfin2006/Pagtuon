import type { Evidence } from '../api/types'

const NAMES = { log: 'Log', ticket: 'Ticket', code: 'Code' }

export function EvidencePanel({ evidence }: { evidence: Evidence[] }) {
  if (evidence.length === 0) return null
  return (
    <section className="evidence" aria-label="Evidence">
      {evidence.map((item, index) => (
        <figure key={index}>
          <figcaption>{NAMES[item.type]}</figcaption>
          {item.type === 'ticket' ? <p>{item.content}</p> : <pre tabIndex={0}>{item.content}</pre>}
        </figure>
      ))}
    </section>
  )
}
