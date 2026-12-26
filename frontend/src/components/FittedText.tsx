import { useLayoutEffect, useRef } from 'react'
import { fitLine, NARROWEST, WIDEST } from './fitting'

type Props = {
  lines: string[]
  /** The font size to aim for, as a percentage of the width. */
  size?: number
}

/**
 * Lettering that fills the width of its box, like a painted route board: each line is stretched or squeezed.
 * Sizes are relative to the box, so nothing has to be measured again when the window changes.
 */
export function FittedText({ lines, size = 17 }: Props) {
  const box = useRef<HTMLSpanElement>(null)
  const text = lines.join('\n')

  useLayoutEffect(() => {
    let mounted = true
    const fit = () => {
      if (mounted) box.current?.querySelectorAll('span').forEach((line) => fitElement(line, size))
    }
    fit()
    // The first measurement may have used the fallback font.
    void document.fonts?.load("900 100px 'Archivo Variable'").then(fit, () => {})
    return () => {
      mounted = false
    }
  }, [text, size])

  return (
    <span className="fitted" ref={box}>
      {/* The space keeps the words of two lines apart for screen readers. */}
      {lines.map((line, index) => [index > 0 && ' ', <span key={index}>{line}</span>])}
    </span>
  )
}

const MEASURING_SIZE = 100

function fitElement(line: HTMLElement, preferredSize: number) {
  line.style.fontSize = `${MEASURING_SIZE}px`
  const widthAt = (stretch: number) => {
    line.style.fontStretch = `${stretch}%`
    return line.getBoundingClientRect().width / MEASURING_SIZE
  }
  const narrowest = widthAt(NARROWEST)
  const widest = widthAt(WIDEST)
  if (narrowest === 0) return
  // The fallback font has only one width.
  const fitted = fitLine(narrowest, Math.max(widest, narrowest + 0.001), preferredSize)
  line.style.fontStretch = `${fitted.stretch}%`
  line.style.fontSize = `${fitted.size * 0.99}cqw`
}
