import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { api } from '../api/client'
import { SkillBoard } from '../components/Board'
import { Brand } from '../components/Brand'
import { ChatMessage } from '../components/ChatMessage'
import { DESCRIPTION, Slogan } from '../components/Pitch'
import { landingScenario as scenario } from './landingScenario'

export function LandingPage() {
  const navigate = useNavigate()

  // Someone who is still logged in goes straight to work. Any error means there is nobody to send there.
  useEffect(() => {
    let mounted = true
    api.progress().then(
      () => mounted && navigate('/scenarios', { replace: true }),
      () => {},
    )
    return () => {
      mounted = false
    }
  }, [navigate])

  return (
    <div className="landing">
      <title>Pagtuon | Train for the job, not just the exam</title>
      <a className="skip-link" href="#main">
        Skip to content
      </a>
      <header className="landing-header">
        <Brand />
        <Link className="button secondary" to="/login">
          Log in
        </Link>
      </header>
      <main id="main" tabIndex={-1}>
        <section className="hero">
          <div className="hero-content">
            <div>
              <h1 className="lettering">
                <Slogan />
              </h1>
              <p className="lead">
                {DESCRIPTION} You get the group chat, the evidence, and coworkers to ask.
              </p>
              <Link className="button large" to="/register">
                Start the first scenario
              </Link>
            </div>
            <section className="hero-chat" aria-label="The group chat of the first scenario">
              <header>
                <p>
                  <strong>{scenario.title}</strong>
                </p>
                <p>Group chat with {scenario.messages.length} people</p>
              </header>
              <ol>
                {scenario.messages.map((message) => (
                  <li key={message.from}>
                    <ChatMessage {...message} />
                  </li>
                ))}
              </ol>
            </section>
          </div>
        </section>
        <FirstQuestion />
        <section className="band">
          <div className="columns">
            <h2>How a scenario works</h2>
            <ol className="explained">
              <li>
                <h3>Read what happened</h3>
                <p>
                  You’re a developer at a company. The chat tells you who is affected and what they need. The evidence
                  tells you what the system did.
                </p>
              </li>
              <li>
                <h3>Fix it one question at a time</h3>
                <p>
                  Find the line that hides the problem, choose what to do about it, then use the same idea on a new
                  case. Wrong answers explain themselves.
                </p>
              </li>
              <li>
                <h3>Learn the part you’re missing</h3>
                <p>
                  A scenario can pause for a short lesson. Stuck on a question? Ask a coworker. The first hint costs 10
                  of the scenario’s 100 XP.
                </p>
              </li>
            </ol>
          </div>
        </section>
        <section className="band tinted">
          <div className="columns even">
            <SkillBoard skill={scenario.skill} />
            <div>
              <h2>Finish with a skill you can name</h2>
              <p>Each scenario ends in one thing you can now do. It goes on your progress page in plain words.</p>
              <Link className="button" to="/register">
                Create an account
              </Link>
            </div>
          </div>
        </section>
      </main>
    </div>
  )
}

function FirstQuestion() {
  const [picked, setPicked] = useState<string | null>(null)
  const answer = scenario.choices.find((choice) => choice.id === picked)
  const [request, status, exception] = scenario.log.split(/ (500) /)
  return (
    <section className="band dark">
      <div className="columns">
        <p className="big-log">
          {request} <mark>{status}</mark> {exception}
        </p>
        <div>
          <h2>That’s the log. {scenario.question}</h2>
          <p>This is the first question of the first scenario. Pick an answer, no account needed.</p>
        </div>
        <div className="try">
          {scenario.choices.map((choice) => (
            <button
              key={choice.id}
              type="button"
              className={choice.correct ? 'right' : undefined}
              aria-pressed={choice.id === picked}
              onClick={() => setPicked(choice.id)}
            >
              {choice.text}
            </button>
          ))}
          <div role="status">
            {answer && (
              <p>
                {!answer.correct && <strong>Not quite. </strong>}
                {answer.feedback}
              </p>
            )}
            {answer?.correct && (
              <p>
                <Link to="/register">Create an account to fix it</Link>
              </p>
            )}
          </div>
        </div>
      </div>
    </section>
  )
}
