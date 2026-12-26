import { ArrowDown, ArrowUp } from 'lucide-react'
import { useState } from 'react'
import type { Option } from '../api/types'
import { Button } from './ui/Button'

type Props = { items: Option[]; order: string[]; onChange: (order: string[]) => void }

/** Ordering with buttons works the same with a mouse, a keyboard, a touch screen and a screen reader. */
export function OrderStepsInput({ items, order, onChange }: Props) {
  const [announcement, setAnnouncement] = useState('')
  const textOf = new Map(items.map((item) => [item.id, item.text]))

  function move(index: number, by: -1 | 1) {
    const target = index + by
    if (target < 0 || target >= order.length) return
    const next = [...order]
    const id = next[index]!
    next[index] = next[target]!
    next[target] = id
    onChange(next)
    setAnnouncement(`${textOf.get(id)} is now number ${target + 1} of ${order.length}.`)
  }

  return (
    <>
      <ol className="ordering">
        {order.map((id, index) => (
          <li key={id}>
            <span>{textOf.get(id)}</span>
            {/* aria-disabled instead of disabled: a disabled button would lose the keyboard focus. */}
            <Button
              variant="secondary"
              aria-label={`Move up: ${textOf.get(id)}`}
              aria-disabled={index === 0}
              onClick={() => move(index, -1)}
            >
              <ArrowUp aria-hidden="true" />
            </Button>
            <Button
              variant="secondary"
              aria-label={`Move down: ${textOf.get(id)}`}
              aria-disabled={index === order.length - 1}
              onClick={() => move(index, 1)}
            >
              <ArrowDown aria-hidden="true" />
            </Button>
          </li>
        ))}
      </ol>
      <p className="visually-hidden" role="status">
        {announcement}
      </p>
    </>
  )
}
