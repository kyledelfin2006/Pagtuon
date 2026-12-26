import { useState } from 'react'
import { useSkipWhenLoggedIn } from '../api/useSkipWhenLoggedIn'
import { Brand } from '../components/Brand'
import { ChatMessage } from '../components/ChatMessage'
import { CustomerScreen } from '../components/landing/CustomerScreen'
import { ScenarioList } from '../components/landing/ScenarioList'
import { TryScenario } from '../components/landing/TryScenario'
import { DESCRIPTION } from '../components/pitch'
import { PublicHeader } from '../components/PublicHeader'
import { ButtonLink } from '../components/ui/Button'
import './LandingPage.css'
import { landingScenario as scenario } from './landingScenario'

/** The customer with the problem, and the colleague who knows where to look. */
const HERO_CHAT = ['Aling Nena', 'Kuya Migs']

export function LandingPage() {
  useSkipWhenLoggedIn()
  const [fixed, setFixed] = useState(false)

  return (
    <div className="ui ui-page">
      <title>Pagtuon | Train for the job, not just the exam</title>
      <a className="skip-link" href="#main">
        Skip to content
      </a>
      <PublicHeader />
      <main id="main" tabIndex={-1}>
        <section className="hero">
          <div className="container">
            <div>
              <h1>Train for the job, not just the exam.</h1>
              <p className="hero-lead">{DESCRIPTION}</p>
              <div className="hero-actions">
                <ButtonLink to="/register">Start learning</ButtonLink>
                <a className="btn btn-quiet" href="#try">
                  Try the first problem
                </a>
              </div>
            </div>
            <section className="hero-scene" aria-label="From the first scenario">
              <ol>
                {scenario.messages
                  .filter((message) => HERO_CHAT.includes(message.from))
                  .map((message) => (
                    <li key={message.from}>
                      <ChatMessage {...message} />
                    </li>
                  ))}
              </ol>
              <CustomerScreen fixed={fixed} />
            </section>
          </div>
        </section>
        <section id="try" className="container landing-section">
          <h2>Why did Aling Nena’s payment fail?</h2>
          <p>You’re the developer. Read the chat and the log, then answer two questions. No account needed.</p>
          <TryScenario fixed={fixed} onFixed={() => setFixed(true)} />
        </section>
        <section className="container landing-section">
          <h2>What you’ll work on</h2>
          <p>Each scenario is a problem at work, and finishing it gives you a skill you can name.</p>
          <ScenarioList />
        </section>
        <section className="container landing-section">
          <h2>How it works</h2>
          <ol className="landing-steps">
            <li>
              <h3>Read the chat</h3>
              <p>Customers and coworkers tell you what went wrong.</p>
            </li>
            <li>
              <h3>Fix the problem</h3>
              <p>Use the logs and the code. If you’re stuck, ask a coworker for a hint.</p>
            </li>
            <li>
              <h3>Earn a skill</h3>
              <p>Each scenario adds one to your progress, such as “{scenario.skill}”.</p>
            </li>
          </ol>
        </section>
        <section className="closing">
          <div className="container">
            <h2>Your coworkers have a problem for you.</h2>
            <ButtonLink to="/register">Start learning</ButtonLink>
          </div>
        </section>
      </main>
      <footer className="container landing-footer">
        <Brand />
        <p>Software engineering, learned on workplace problems.</p>
      </footer>
    </div>
  )
}
