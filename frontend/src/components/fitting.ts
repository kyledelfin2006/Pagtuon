/** The narrowest and widest shapes of the heading font, in percent. */
export const NARROWEST = 62
export const WIDEST = 125
/** Short words would become enormous if they had to fill the line. */
const LARGEST_SIZE = 24

/**
 * Chooses how wide the letters are and how large the text is, so that a line fills its box.
 * The widths are those of the text in its narrowest and widest shape, as a multiple of the font size.
 * Sizes are a percentage of the width of the box.
 */
export function fitLine(narrowest: number, widest: number, preferredSize: number) {
  const wanted = 100 / preferredSize
  const share = Math.min(1, Math.max(0, (wanted - narrowest) / (widest - narrowest)))
  const width = narrowest + share * (widest - narrowest)
  return {
    stretch: NARROWEST + share * (WIDEST - NARROWEST),
    size: Math.min(LARGEST_SIZE, 100 / width),
  }
}

const LONGEST_LINE = 18

/** Breaks a phrase into lines of similar length: two for a short phrase, more for a long one. */
export function splitLines(text: string): string[] {
  const words = text.trim().split(/\s+/)
  const count = Math.min(words.length, Math.max(2, Math.ceil(text.length / LONGEST_LINE)))
  return split(words, count)
}

function split(words: string[], count: number): string[] {
  if (count === 1) return [words.join(' ')]
  let best: string[] = []
  for (let first = 1; first <= words.length - count + 1; first++) {
    const lines = [words.slice(0, first).join(' '), ...split(words.slice(first), count - 1)]
    if (best.length === 0 || longest(lines) < longest(best)) best = lines
  }
  return best
}

function longest(lines: string[]) {
  return Math.max(...lines.map((line) => line.length))
}
