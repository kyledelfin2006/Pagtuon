import { CircleAlert, Info } from 'lucide-react'
import { landingScenario as scenario } from '../../pages/landingScenario'
import './CustomerScreen.css'

type Props = {
  /** Whether the app says what went wrong. */
  fixed: boolean
  /** Shows the old message for a moment before the new one. */
  showChange?: boolean
}

/** The payment screen on Aling Nena's phone. */
export function CustomerScreen({ fixed, showChange = false }: Props) {
  return (
    <figure className="customer-screen" aria-label="Aling Nena’s phone">
      <p className="customer-screen-title">Send money</p>
      <p className="customer-screen-amount">{scenario.payment.amount}</p>
      <div className={showChange ? 'customer-screen-result changing' : 'customer-screen-result'}>
        {(!fixed || showChange) && (
          <p className="vague" aria-hidden={fixed || undefined}>
            <CircleAlert aria-hidden="true" />
            {scenario.title}
          </p>
        )}
        {fixed && (
          <div className="clear">
            <p>
              <Info aria-hidden="true" />
              {scenario.clearMessage}
            </p>
            <p className="customer-screen-balance">Balance: {scenario.payment.balance}</p>
          </div>
        )}
      </div>
    </figure>
  )
}
