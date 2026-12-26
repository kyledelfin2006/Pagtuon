import { scenarioGroups } from '../../pages/landingScenario'
import './ScenarioList.css'

/** Every scenario with the skill it teaches, from easy to hard. */
export function ScenarioList() {
  return (
    <div className="scenario-groups">
      {scenarioGroups.map(({ difficulty, scenarios }) => (
        <section key={difficulty} className="scenario-group">
          <h3>{difficulty}</h3>
          <ul>
            {scenarios.map(({ title, skill }) => (
              <li key={title}>
                <strong>{title}</strong>
                <span>{skill}</span>
              </li>
            ))}
          </ul>
        </section>
      ))}
    </div>
  )
}
