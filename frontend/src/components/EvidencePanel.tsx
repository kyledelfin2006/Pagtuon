import { CodeXml, SquareTerminal, Ticket } from 'lucide-react'
import { useState } from 'react'
import type { Evidence } from '../api/types'
import './EvidencePanel.css'
import { Tabs } from './ui/Tabs'

const KINDS = {
  log: { name: 'Server log', Icon: SquareTerminal },
  ticket: { name: 'Ticket', Icon: Ticket },
  code: { name: 'Code', Icon: CodeXml },
}

export function EvidencePanel({ evidence }: { evidence: Evidence[] }) {
  const [open, setOpen] = useState('0')
  const shown = evidence[Number(open)]
  if (!shown) return null

  const tabs = evidence.map((item, index) => {
    const { name, Icon } = KINDS[item.type]
    const same = evidence.filter((other) => other.type === item.type)
    return {
      id: String(index),
      label: (
        <>
          <Icon aria-hidden="true" />
          {same.length > 1 ? `${name} ${same.indexOf(item) + 1}` : name}
        </>
      ),
    }
  })
  return (
    <section className="evidence panel" aria-label="Evidence">
      <Tabs label="Pieces of evidence" tabs={tabs} active={open} onOpen={setOpen} />
      {shown.type === 'ticket' ? <p className="ticket">{shown.content}</p> : <pre>{shown.content}</pre>}
    </section>
  )
}
