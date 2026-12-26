import './Initial.css'

/** The first letter of a name in a circle. It is decoration, so the name or a label must stand beside it. */
export function Initial({ name }: { name: string }) {
  // Array.from keeps a character made of two code units whole.
  return (
    <span className="initial" aria-hidden="true">
      {Array.from(name)[0]?.toUpperCase()}
    </span>
  )
}
