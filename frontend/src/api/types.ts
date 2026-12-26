// These types mirror the *View records of the backend.

export type User = { id: number; email: string; displayName: string; role: 'USER' | 'ADMIN' }

export type Profile = { displayName: string; email: string; role: User['role']; createdAt: string }

export type ScenarioStatus = 'locked' | 'open' | 'done'
export type Difficulty = 'beginner' | 'intermediate' | 'advanced'

export type ScenarioSummary = {
  id: string
  title: string
  skill: string
  difficulty: Difficulty
  xp: number
  status: ScenarioStatus
  /** The first message, which shows what the scenario is about. */
  opening: Message
}

export type Message = { from: string; role: string; text: string; channel: 'group' | 'direct' }
export type Evidence = { type: 'log' | 'ticket' | 'code'; content: string }
export type Hint = { stepId: string; level: number; from: string; text: string; cost: number }
export type Option = { id: string; text: string }

type StepBase = {
  id: string
  question: string
  nextHint: { from: string; cost: number } | null
  suggestHint: boolean
}
export type ChoiceStep = StepBase & { type: 'choice'; choices: Option[] }
export type SpotBugStep = StepBase & { type: 'spot_bug'; lines: string[] }
export type OrderStep = StepBase & { type: 'order_steps'; items: Option[] }
export type Step = ChoiceStep | SpotBugStep | OrderStep

export type Scenario = {
  id: string
  title: string
  skill: string
  xp: number
  status: ScenarioStatus
  messages: Message[]
  evidence: Evidence[]
  /** Counts from 1. While a lesson has to be passed, this is the question after it. */
  stepNumber: number
  stepCount: number
  /** Null while the quick check of requiredLessonId still has to be passed. */
  currentStep: Step | null
  requiredLessonId: string | null
  revealedHints: Hint[]
}

export type Answer = { choiceId: string } | { line: number } | { order: string[] }

export type AnswerResult = {
  correct: boolean
  feedback: string
  /** Null until the scenario is completed. 0 for a replay. */
  xpEarned: number | null
  nextStepId: string | null
}

export type LessonModule = { module: string; lessons: { id: string; title: string; passed: boolean }[] }

export type Lesson = {
  id: string
  module: string
  title: string
  markdown: string
  quickCheck: { id: string; question: string; choices: string[] }[]
  passed: boolean
}

export type QuizResult = {
  passed: boolean
  wrongQuestionIds: string[]
  /** By question id. Only sent once every answer is right. */
  explanations?: Record<string, string>
}

export type Progress = {
  totalXp: number
  level: number
  completedScenarios: { id: string; title: string; xpEarned: number; completedAt: string }[]
  skills: string[]
}
