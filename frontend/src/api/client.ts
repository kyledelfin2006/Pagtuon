import type {
  Answer,
  AnswerResult,
  Hint,
  Lesson,
  LessonModule,
  Profile,
  Progress,
  QuizResult,
  Scenario,
  ScenarioSummary,
  User,
} from './types'

export class ApiError extends Error {
  readonly status: number
  readonly code: string

  constructor(status: number, code: string, message: string) {
    super(message)
    this.status = status
    this.code = code
  }
}

let csrf: { headerName: string; token: string } | null = null
let onSignedOut: () => void = () => {}

/** Called when the server says the session is over. */
export function setSignedOutHandler(handler: () => void) {
  onSignedOut = handler
}

async function send<T>(method: 'GET' | 'POST', path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (method === 'POST') {
    csrf ??= await send<{ headerName: string; token: string }>('GET', '/auth/csrf')
    headers[csrf.headerName] = csrf.token
    headers['Content-Type'] = 'application/json'
  }

  let response: Response
  try {
    response = await fetch('/api' + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'OFFLINE', 'Pagtuon cannot be reached. Check your connection and try again.')
  }

  if (response.status === 204) return undefined as T
  const data = await response.json().catch(() => null)
  if (response.ok && data !== null) return data as T
  throw new ApiError(
    response.status,
    data?.code ?? 'UNKNOWN',
    data?.message ?? 'Pagtuon is not responding properly. Try again in a moment.',
  )
}

async function request<T>(method: 'GET' | 'POST', path: string, body?: unknown): Promise<T> {
  try {
    return await send<T>(method, path, body)
  } catch (error) {
    if (!(error instanceof ApiError)) throw error
    if (error.code === 'CSRF_INVALID') {
      // The token belongs to an older session, for example after the server restarted. It was refused
      // before anything happened, so one retry with a new token is safe.
      csrf = null
      return await send<T>(method, path, body)
    }
    if (error.code === 'UNAUTHENTICATED') onSignedOut()
    throw error
  }
}

const id = encodeURIComponent

export const api = {
  register: (email: string, password: string, displayName: string) =>
    request<User>('POST', '/auth/register', { email, password, displayName }),

  async login(email: string, password: string) {
    const user = await request<User>('POST', '/auth/login', { email, password })
    csrf = null // Logging in and out both replace the token.
    return user
  },

  async logout() {
    await request<void>('POST', '/auth/logout')
    csrf = null
  },

  track: () => request<{ scenarios: ScenarioSummary[] }>('GET', '/tracks/backend'),
  scenario: (scenarioId: string) => request<Scenario>('GET', `/scenarios/${id(scenarioId)}`),
  answer: (scenarioId: string, stepId: string, answer: Answer) =>
    request<AnswerResult>('POST', `/scenarios/${id(scenarioId)}/answers`, { stepId, ...answer }),
  hint: (scenarioId: string, stepId: string) =>
    request<Hint>('POST', `/scenarios/${id(scenarioId)}/hints`, { stepId }),

  lessons: () => request<LessonModule[]>('GET', '/lessons'),
  lesson: (lessonId: string) => request<Lesson>('GET', `/lessons/${id(lessonId)}`),
  quiz: (lessonId: string, answers: Record<string, number>) =>
    request<QuizResult>('POST', `/lessons/${id(lessonId)}/quiz`, { answers }),

  profile: () => request<Profile>('GET', '/me'),
  progress: () => request<Progress>('GET', '/me/progress'),
}
