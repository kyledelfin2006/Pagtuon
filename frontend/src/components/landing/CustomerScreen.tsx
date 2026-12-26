import { ArrowLeft, BatteryMedium, CircleAlert, Info, Signal, Wifi } from 'lucide-react'
import { landingScenario as scenario } from '../../pages/landingScenario'
import './CustomerScreen.css'

type Props = {
  /** Whether the app says what went wrong. */
  fixed: boolean
  /** Shows the old message for a moment before the new one. */
  showChange?: boolean
}

/** The payment screen on Aling Nena's phone. It is a picture: what looks like a button there can't be pressed. */
export function CustomerScreen({ fixed, showChange = false }: Props) {
  return (
    <figure className="customer-screen" aria-label="Aling Nena’s phone">
      <div className="customer-screen-display">
        <div className="phone-status" aria-hidden="true">
          {scenario.payment.time}
          <span className="phone-camera" />
          <span className="phone-signals">
            <Signal />
            <Wifi />
            <BatteryMedium />
          </span>
        </div>
        <div className="customer-screen-title">
          <ArrowLeft aria-hidden="true" />
          <p>Send money</p>
        </div>
        <div className="customer-screen-form">
          <p className="customer-screen-receiver" aria-hidden="true">
            To <span>•••• 4821</span>
          </p>
          <p className="customer-screen-amount">{scenario.payment.amount}</p>
          <DrawnButton>Send</DrawnButton>
        </div>
        <div className={showChange ? 'customer-screen-result changing' : 'customer-screen-result'}>
          {(!fixed || showChange) && (
            <div className="vague" aria-hidden={fixed || undefined}>
              <p>
                <CircleAlert aria-hidden="true" />
                {scenario.title}
              </p>
              <DrawnButton>OK</DrawnButton>
            </div>
          )}
          {/* The balance only shows here, because it gives away the answer to the first question. */}
          {fixed && (
            <div className="clear">
              <p>
                <Info aria-hidden="true" />
                {scenario.clearMessage}
              </p>
              <p className="customer-screen-balance">Balance: {scenario.payment.balance}</p>
              <DrawnButton>Cash in</DrawnButton>
            </div>
          )}
        </div>
      </div>
    </figure>
  )
}

function DrawnButton({ children }: { children: string }) {
  return (
    <span className="drawn-button" aria-hidden="true">
      {children}
    </span>
  )
}
