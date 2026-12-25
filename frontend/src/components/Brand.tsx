import mark from '../assets/mark.png'
import wordmark from '../assets/wordmark.png'

export function Brand() {
  return (
    <span className="brand">
      <img src={mark} alt="" />
      <img src={wordmark} alt="Pagtuon" />
    </span>
  )
}
