# Pagtuon architecture

How the MVP is built and why, written to be studied next to the code. Section 9 suggests a reading order.

---

## 1. Architecture

```
Browser ──> caddy (HTTPS) ──> web (nginx: React files, proxies /api) ──> api (Spring Boot) ──> db (PostgreSQL)
                                                                            │
                                                                            └── content/ JSON + Markdown, read once at startup
```

One Spring Boot application, split into packages by feature. Three ideas explain most of the design:

1. **Content is files; progress is rows.** Lessons and scenarios are immutable Java objects held in memory. The database stores only what learners did.
2. **The server is the only judge.** Internal content classes contain answers. They are never returned from a controller; separate `View` records are, and those have no answer fields to leak.
3. **The database settles races.** Unique constraints and one row lock per user and scenario make double submits safe.

### Conversations work like a company chat

Characters talk to the learner the way colleagues do: in a **group chat** or through **personal messages**.

| What happens | Where it appears |
|---|---|
| Scenario `messages` | The group chat by default, or a personal chat with the sender when marked `direct` |
| Asking for a hint | The learner messages the character, for example "Message Kuya Migs (10 XP)" |
| The hint itself | A personal message from the hint's `from` character |
| Suggestion after two wrong answers | A prompt to message that same character |
| Answers and their feedback | The answer area on the right, as the spec's screen table says |

- **Content format:** each message gets one optional field, `channel`: `group` (default) or `direct`. The spec's scenario 001 is still recognisable: its messages and steps are there, with more evidence and steps added. All of its messages appear in the group chat, including the one from Aling Nena, the customer. Moving a message to a personal chat is a one-word content edit.
- **Group name:** the scenario title, so no name is invented.
- **History stays:** the API returns every hint already revealed in the scenario, not only the current step's, so personal chats keep their history like a real chat app.
- **No free typing:** learners send answers and hint requests through controls. Typed conversation would need AI replies, which the spec excludes from the MVP.

### Packages and allowed dependencies

```
scenario ──> progress ──> content
   │            │            │
   └────────────┴────────────┴──> common        account ──> common
```

| Package | Owns | Tables |
|---|---|---|
| `account` | Users, log in, sessions, security rules, rate limits | `users` |
| `content` | Loading and validating files, the in-memory catalog | none |
| `progress` | Position, XP, levels, skills, quiz passes, lesson endpoints | `scenario_progress`, `skills_earned`, `quiz_passes` |
| `scenario` | Playing a scenario: grading, hints, track list | `attempts`, `hint_usage` |
| `common` | Errors, request size limit, security event log (an addition to the spec's tree) | none |

Controllers in `scenario` and `progress` also use `account.security.CurrentUser` to learn who is calling. No arrow points backwards, so each package can be read after the ones it depends on.

Inside each feature, classes are grouped by layer:

| Sub-package | Holds | In |
|---|---|---|
| `controller` | HTTP endpoints | `account`, `progress`, `scenario` |
| `service` | Use cases and their rules; in `content`, the loader, validator and catalog | all features |
| `repository` | Spring Data interfaces | `account`, `progress`, `scenario` |
| `domain` | Entities, content records and pure rules such as `XpRules` | all features |
| `dto` | Request and response records | `account`, `progress`, `scenario`, `common` |
| Others | `account.security`, `scenario.mapper`, `content.config`, `content.exception`, `common.exception`, `common.web`, `common.logging` | as named |

Java treats each sub-package as separate, so a class used from another layer has to be `public`. The dependency arrows above are a convention that the compiler does not enforce.

The code uses plain controller → service → repository layers, not hexagonal ports and adapters, because ports with a single implementation would add files without benefit.

---

## 2. Repository layout

```
pagtuon/
  backend/     pom.xml, mvnw, .mvn/, Dockerfile, src/
  frontend/    src/, e2e/, nginx/, Dockerfile
  content/backend/lessons/ and scenarios/
  caddy/       Caddyfile
  docs/architecture.md
  compose.yaml   compose.demo.yaml   compose.prod.yaml
  .env (ignored)   .env.example   .gitignore   .dockerignore
  .github/workflows/ci.yml
```

### Secrets and `.env`

One `.env` file at the repository root holds local settings. It is used everywhere and never committed.

**Hidden**
- `.gitignore` excludes `.env` and `.env.*`, but keeps `!.env.example`. It is in place before the first `git add`, so `.env` never enters the history.
- `.dockerignore` excludes the same files, so secrets are not copied into images.
- `.env.example` is committed with the variable names and an empty password.
- To check: `git check-ignore .env` prints `.env`, and `git ls-files` does not list it.

**Integrated**
- Docker Compose reads `.env` by itself. A missing password stops it with a clear message: `${POSTGRES_PASSWORD:?copy .env.example to .env}`.
- Spring Boot reads the same file when run from IntelliJ or Maven, through `spring.config.import` with `optional:file:.env[.properties]` and `optional:file:../.env[.properties]`. Real environment variables take priority, which is what production will use.
- Tests need no `.env`, because Testcontainers supplies the database connection. CI writes a throwaway `.env` with a random password.

Variables: `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_PORT` (5433, so it does not clash with a PostgreSQL you already run), `WEB_PORT`, `API_PORT`, `SITE_ADDRESS` (production only), `SESSION_COOKIE_SECURE`, `DEMO_USERS`, `CONTENT_PATH`, and `COMPOSE_FILE` with `COMPOSE_PATH_SEPARATOR`, which choose the environment.

### Environments

`compose.yaml` is the base. `compose.demo.yaml` and `compose.prod.yaml` each add only their differences, listed in the README, so the demo stays close enough to production to reproduce its problems.

- Put a change in the base unless there is a reason for the environments to differ.
- Production fixes `DEMO_USERS` and `SESSION_COOKIE_SECURE` in the file, so `.env` cannot weaken them. CI checks this.
- Caddy is the only service visitors reach. The demo runs it over plain HTTP, because a trusted certificate needs a public domain; everything behind it is the same as in production.
- Each environment has its own project name, so its own containers and database volume. Deleting the demo's data cannot touch production.

---

## 3. Backend classes

### 3.1 `common`

| Class | Role |
|---|---|
| `ApiException(HttpStatus status, String code, String message)` | Thrown by services for every expected failure |
| `ApiError(String code, String message)` | The error body |
| `ApiExceptionHandler` (`@RestControllerAdvice`) | Maps `ApiException`, validation errors and malformed JSON to `ApiError`. Unexpected exceptions are logged and return a generic 500 |
| `ApiErrorWriter` | Writes the same error body from servlet filters, which run before controllers |
| `BodySizeFilter` | Refuses bodies over 64 KB, or without a stated length, before reading them |
| `SecurityEventLogger` | Records log ins, failures, rate limits and refused access |

This is the same lesson scenario 001 teaches: name expected cases, log unexpected ones, hide internals.

### 3.2 `content`

**Model (records)**
- `Lesson(id, module, title, order, body, quickCheck)`, `QuizQuestion(id, question, choices, answer, explanation)`
- `Scenario(id, track, title, skill, difficulty, lessonId, lessonAfterStep, xp, messages, evidence, start, steps)` with `firstStepAfterLesson()`
- `Message(from, role, text, channel)` with `enum Channel { GROUP, DIRECT }`; a missing channel becomes `GROUP`
- `Evidence`, `Hint(from, text)`, `Choice(id, text, correct, feedback)`, `Item(id, text)`, `StepFeedback(correct, incorrect)`
- `sealed interface Step permits ChoiceStep, SpotBugStep, OrderStepsStep`, with `question()`, `hints()` and `next()`

`Step` is **sealed** so the compiler knows all three types. A `switch` over it needs no `default`, and adding a fourth type later breaks compilation everywhere it must be handled. Jackson picks the record from the JSON `type` field through `@JsonTypeInfo` and `@JsonSubTypes`.

**Behaviour**

| Class | Methods | Role |
|---|---|---|
| `ContentProperties` | `path` | `pagtuon.content.path`, set by environment variable |
| `ContentLoader` | `ContentCatalog load(Path root)` | Reads files with a strict `JsonMapper` (unknown fields and duplicate keys fail), then validates |
| `ContentValidator` | `List<String> validate(...)` | Collects **every** problem with its file name, so an author fixes them in one pass |
| `ContentCatalog` | `scenario(id)`, `scenarios()`, `previousOf(scenario)`, `lesson(id)`, `lessons()`, `markdown(lesson)` | Immutable lookup. Unknown id throws a 404 `ApiException` |
| `ContentConfig` | `@Bean ContentCatalog` | Loads at startup; an `InvalidContentException` stops the application |

**Validation rules**
- Required fields present; ids unique; lesson id matches its file name; Markdown body exists inside the lessons folder; no duplicate order within a module.
- `quickCheck` is not empty, each `answer` is within range, and each question has an `explanation`.
- `difficulty` is beginner, intermediate or advanced; `xp` is 100 whatever the difficulty; `lessonId` exists; `lessonAfterStep` exists and is not the last step.
- `start` and every `next` exist; the chain ends, has no loops and reaches every step.
- At most three hints, each with `from` and `text`; evidence type is log, ticket or code; message channel, when given, is group or direct.
- choice: unique ids, at least one correct, feedback on every choice. spot_bug: `correctLine` within `lines`. order_steps: `correctOrder` lists each item exactly once.

**Scenario order** comes from the file name prefix (`001-`), since the schema has no order field.

### 3.3 `account`

| Class | Methods | Role |
|---|---|---|
| `User`, `UserRepository` | `findByEmail` | JPA entity and lookup |
| `CurrentUser` | implements `UserDetails`; `id()` | What the session stores; injected with `@AuthenticationPrincipal` |
| `AccountService` | `register(RegisterRequest)`, `loadUserByUsername(email)` | Normalises email, hashes the password, saves; an email already in the table gives 409 `EMAIL_TAKEN`. Also lets Spring Security find users |
| `AuthController` | `csrf`, `register`, `login`, `logout` | HTTP only |
| `SecurityConfig` | `securityFilterChain`, `passwordEncoder`, `authenticationManager`, `sessionAuthenticationStrategy` | Deny by default; JSON 401 and 403 responses |
| `RateLimitFilter` | `doFilterInternal` | Counts per IP; returns 429 `RATE_LIMITED` |
| `LoginAttemptLimiter` | `requireAllowed(email)`, `recordFailure`, `reset` | Counts failed log ins per account |
| `DemoUsers` | `run` | With `DEMO_USERS=true`, creates the two demo accounts in the README at startup. Off by default |
| `AttemptCounter` | `tryAcquire(key)`, `isExhausted(key)`, `reset(key)` | The fixed-window counter behind both, in a Caffeine cache |

**Roles:** `enum Role { USER, ADMIN }`, stored in `users.role`.

| Role | Gets it by | Can do in the MVP |
|---|---|---|
| `USER` | Registering; always the default | Everything in the spec, on their own progress only |
| `ADMIN` | A database update (below), or the demo admin account | The same as a user, plus access to `/api/admin/**`, which has no endpoints yet |

- `RegisterRequest` has no role field, and a request that sends one is still registered as `USER`, so nobody can make themselves an admin.
- `CurrentUser.getAuthorities()` returns `ROLE_USER` or `ROLE_ADMIN`. `SecurityConfig` restricts `/api/admin/**` to admins, so later admin features are protected from the start.
- `UserView(id, email, displayName, role)` tells the web app the role. The server never relies on the web app to enforce it.
- An admin cannot read or change another user's progress. The spec forbids it and defines no exception.
- A role change takes effect at the next log in, because the session holds the role.
- To make someone an admin, replace the email and run this from the repository root:

  ```powershell
  docker compose exec db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "UPDATE users SET role = $$ADMIN$$ WHERE email = $$you@example.com$$"'
  ```

**Log in sequence**
1. `GET /api/auth/csrf` returns `{headerName, token}`. The browser sends that header on every POST.
2. `AuthController.login` calls `AuthenticationManager.authenticate`, which checks BCrypt.
3. `SessionAuthenticationStrategy` changes the session id (stops session fixation) and replaces the CSRF token.
4. `SecurityContextRepository.saveContext` stores the user in the session. Custom log in endpoints must do this explicitly; forgetting it is the classic "log in works, next request is 401" bug.
5. The client fetches a fresh CSRF token.

Details:
- Passwords need at least 8 characters and at most 72 bytes, the BCrypt limit.
- Wrong email and wrong password give the same 401.
- Cookies are HttpOnly, Secure and SameSite=Lax. `SESSION_COOKIE_SECURE` defaults to true; Chrome and Firefox accept that on `http://localhost`, Safari does not.
- Limits are properties: per IP, log in 10 per minute and registration 5 per hour; per account, 10 failed log ins in 15 minutes. Caddy overwrites `X-Forwarded-For` with the address the visitor connected from. nginx accepts it only from private addresses and publishes no port, so clients cannot forge an address. IPv6 is on in the Docker network; without it, visitors using IPv6 would share one address.
- Sessions and counters live in memory: a restart signs everyone out, and this suits one API instance.

### 3.4 `progress`

| Class | Methods | Role |
|---|---|---|
| `ScenarioProgress` | `moveTo(stepId)`, `complete(xp)`, `isCompleted()` | Entity that guards its own state changes |
| `ScenarioProgressRepository` | `insertIfAbsent(...)`, `findForUpdate(...)`, `findCompleted(userId)` | `ON CONFLICT DO NOTHING`, then `SELECT … FOR UPDATE` |
| `QuizPass`, `SkillEarned` and repositories | `insertIfAbsent` | Repeating the action is harmless |
| `XpRules` | `hintCost(level)`, `scenarioXp(totalHintCost)`, `level(totalXp)` | Pure functions: 10/15/25, `max(50, 100 - cost)`, `1 + xp / 300` |
| `ProgressService` | `status`, `requireUnlocked`, `lockOrStart`, `needsLesson`, `finish`, `summary` | Rules on position and unlocking |
| `LessonService` | `modules(userId)`, `view(userId, lessonId)`, `submitQuiz(userId, lessonId, answers)` | Lessons without their answers, and grading of quick checks |
| `LessonController`, `ProgressController` | the `/api/lessons` and `/api/me/progress` endpoints | |
| `account.ProfileController` | `GET /api/me` | The signed-in user's name, email, role and joining date |

`QuizResult` returns `passed`, `wrongQuestionIds` and, **only when passed**, an explanation for each question. A failed attempt gets no explanations, because they would give the answers away. Missing or unknown question ids give 400.

### 3.5 `scenario`

| Class | Methods | Role |
|---|---|---|
| `Attempt`, `HintUsage` and repositories | `countWrongSinceLastCorrect`, `findByUserIdAndScenarioIdOrderById` | History and hint costs. `answer_json` is `jsonb` |
| `Grader` | `Grade grade(Step, AnswerRequest)` | Pure logic, one `switch` over the sealed type. Returns `Grade(correct, feedback)`; a malformed answer gives 400 |
| `ScenarioService` | `view`, `answer`, `revealHint` | The use cases; each write is one transaction |
| `ScenarioViewMapper` | `step(...)`, `hint(...)` | The **only** place content becomes a response |
| `ScenarioController`, `TrackController` | the scenario and track endpoints | |

**Request and responses**
- `AnswerRequest(stepId, choiceId, line, order)`: exactly the one field matching the step type must be set.
- `AnswerResult(correct, feedback, xpEarned, nextStepId)`
- `HintView(stepId, level, from, text, cost)`, shown as a personal message from `from`
- Messages and evidence hold nothing secret, so the content records are sent as they are
- `ScenarioView(id, title, skill, xp, status, messages, evidence, stepNumber, stepCount, currentStep, requiredLessonId, revealedHints)`
- `StepView` holds id, type, question and choices (id and text), lines or items, plus `nextHint` (whom to message and the cost, never the text; null when none are left) and `suggestHint` (true after two wrong answers).
- `revealedHints` covers the whole scenario, in the order revealed.
- order_steps items use a shuffle seeded by user, scenario and step, so they do not jump around on reload. They are sorted by id first, so that undoing the shuffle cannot reveal the order in the file. Authors should not use ids that give the order away.

### 3.6 How `answer` works, the core of the system

```
ScenarioController.answer(currentUser, id, request)
└─ ScenarioService.answer            @Transactional
   1. catalog.scenario(id)                    unknown → 404
   2. progress.requireUnlocked(user, s)       locked  → 403 SCENARIO_LOCKED
   3. scenario.step(stepId)                   unknown → 404
   4. progress.lockOrStart(user, s)           row lock: later submits wait here
   5. stepId == progress.currentStep?         no      → 409 STEP_MISMATCH
   6. lesson due and quiz not passed?         yes     → 409 LESSON_REQUIRED
   7. grader.grade(step, request)             malformed → 400 INVALID_ANSWER
   8. save Attempt
   9. wrong        → feedback, same step
      has next     → row.moveTo(next)
      last step    → progress.finish(): XP from hint_usage, skill row
```

**Double submit of the last answer.** Both requests reach step 4 and one waits. The first awards XP and commits. The second then reads the updated row, no longer matches the current step and gets 409. The lock query must be the first read of that row in the transaction, otherwise Hibernate would return a stale cached copy.

**Hints** use the same guards and lock, then insert the next level into `hint_usage`; its unique constraint is the backstop. No hint left gives 409 `NO_MORE_HINTS`.

---

### 3.7 How XP connects a user to their progress

XP is not stored on the user. It belongs to a completed scenario and is added up when asked for, so the total cannot drift away from the work behind it.

```
users (id 7)
  ├─ hint_usage          step "fix": level 1 cost 10, level 2 cost 15     spent while playing
  └─ scenario_progress   backend-001, COMPLETED, xp_earned 75             100 - 25, written once
                         total = sum of xp_earned, level = 1 + total / 300
```

---

## 4. Database

`V1__create_schema.sql` creates the spec's six tables, with `bigint` identity keys, `timestamptz` dates, foreign keys to `users`, `role` limited to `USER` or `ADMIN` (default `USER`), checks on `status` and `hint_level`, and an index on `attempts(user_id, scenario_id, step_id)`. Flyway owns the schema; Hibernate only validates it (`ddl-auto: validate`). `open-in-view` is off, so queries happen only in services. Scenario and lesson ids have no foreign key because content lives in files.

---

## 5. Security

Based on the spec's security section and the current OWASP Top 10 (2025).

### Cross-site scripting (XSS)

Text that could carry a script: display names (typed by users), and chat messages, evidence, hints, feedback and lesson Markdown (from content files). Four layers, so one mistake is not enough:

1. **Escape on output.** React escapes all text. `dangerouslySetInnerHTML`, `innerHTML` and `eval` are banned, and CI fails if they appear in `frontend/src`.
2. **Sanitize Markdown.** `react-markdown` without raw HTML support, plus `rehype-sanitize` with its strict default list. Links allow only safe protocols such as `https`.
3. **Content Security Policy** sent by nginx, so an injected script still does not run:
   `default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self'; connect-src 'self'; object-src 'none'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'`
   There is no `unsafe-inline`; all scripts and styles are built files. API responses use `default-src 'none'`.
4. **Limit the damage.** The session cookie is HttpOnly, nothing sensitive goes in `localStorage`, and `X-Content-Type-Options: nosniff` stops JSON being treated as a page.

Display names are 1 to 50 characters without control characters. They are stored as typed and escaped when shown; stripping HTML on input damages real names and is not a reliable defence.

### OWASP Top 10:2025

| Risk | What Pagtuon does |
|---|---|
| **A01 Broken access control** | Deny by default. User id comes only from the session, and no endpoint accepts one. Locked scenarios are checked on every write. `/api/admin/**` is admin only. CSRF tokens on every POST; no CORS. The server makes no outbound requests from user input, so there is no SSRF path |
| **A02 Security misconfiguration** | Security headers, including `Referrer-Policy` and `Permissions-Policy`. Actuator exposes health only and nginx does not proxy it. No stack traces in errors. The API and nginx run as non-root; Caddy keeps only the permission to open ports 80 and 443. The demo publishes its ports on `127.0.0.1` only; production publishes only Caddy |
| **A03 Supply chain failures** | Dependabot; `npm ci` with a lockfile; Trivy scans dependencies and images in CI and fails on fixable high or critical findings. GitHub Actions are pinned to commit SHAs with read-only permissions |
| **A04 Cryptographic failures** | BCrypt at cost 12. Secrets only in `.env` or the environment. Secure cookies. In production Caddy provides HTTPS, renews the certificate and sends HSTS |
| **A05 Injection** | Bound parameters for all SQL, never string building. Validated request records with length limits. Lesson file paths cannot leave the lessons folder. XSS as above |
| **A06 Insecure design** | Answers are never in response types. Grading and XP are server only. Row lock and unique constraints prevent double awards |
| **A07 Authentication failures** | Limits per IP and per account. Same message and similar timing for unknown email and wrong password. New session id at log in, session destroyed at log out, 2-hour idle timeout, and 15 minutes for visitors who have not logged in |
| **A08 Integrity failures** | Strict JSON with a fixed list of step types and no open-ended deserialization. Content validated in CI and at startup. Flyway checksums detect edited migrations |
| **A09 Logging and alerting failures** | `SecurityEventLogger` records log ins, failures, rate limits and refused access as structured JSON, which also blocks forged log lines. Passwords, tokens, session ids, emails and answers are never logged. Alerting waits for a host |
| **A10 Exceptional conditions** | One error handler with generic 500s. Failures roll back the transaction and refuse access. Request bodies are capped at 64 KB and transactions at 10 seconds |

### Accepted limits in the MVP

- No multi-factor sign-in, email verification, password reset or breached-password check. None is in the spec; the last three are recommended before a public launch.
- `EMAIL_TAKEN` reveals that an account exists. Avoiding that needs email verification, so registration is rate limited instead.
- Someone could briefly block another person's log in by failing 10 times on their email. The block lasts at most 15 minutes and does not affect sessions already open.

### Security tests

| Build step | Tests |
|---|---|
| 1 | Errors contain no stack trace; only the health check is exposed |
| 2 | Path traversal in a lesson `body`, unknown step types and unknown fields are rejected |
| 3 | CSRF, session fixation, cookie flags, headers, both rate limits, equal log in errors, SQL injection strings treated as plain text, no secrets in captured logs |
| 4 and 5 | Cross-user access, locked scenarios, leak test, oversized and malformed bodies |
| 6 and 7 | `<script>`, `onerror` and `javascript:` payloads in Markdown, chat text and display names do not run; Playwright confirms the policy header and no violations in normal use |

---

## 6. Decisions where the spec is silent

| Gap | Decision |
|---|---|
| Starting a scenario | The first answer or hint creates the row; GET never writes |
| Replays have no endpoint | On completion the current step returns to `start` and status stays done. Answering again is a replay. Finishing it returns `xpEarned: 0`; its hints cost 0 |
| Waiting for the quick check | GET returns `currentStep: null` and `requiredLessonId` |
| Lesson passed earlier from the lesson list | It counts; the learner is not asked again |
| Registering | Returns the user only, as the spec's table says; the web app then logs in |
| Role values | `USER` and `ADMIN`. No admin screens or endpoints, since the spec leaves the admin editor out of the MVP |
| Extra statuses | 429 for rate limits; 409 also for `EMAIL_TAKEN`, `LESSON_REQUIRED`, `NO_MORE_HINTS` |
| Two quick hint requests | Reveal two hints, since the body has only `stepId`. The button is disabled while a request runs |
| How long a lesson may be | Each opens with "The essentials", which is enough for the quick check and the scenario. The rest goes deeper and is not graded |
| Lessons in the REST APIs module | Four are built. [The roadmap](lessons/rest-apis.md) lists the others and records the decisions |

---

## 7. Tests

| Where | What it proves |
|---|---|
| `XpRulesTest`, `GraderTest` | The rules, without Spring or a database |
| `ContentLoaderTest` | Every way to break a content file is caught, and stops startup |
| `RealContentTest` | The published content is valid, lessons are in teaching order, and scenarios go from easy to hard |
| `AccountTest` | Log in, CSRF, cookies, headers, roles, rate limits, nothing secret in the logs |
| `DemoUsersTest` | The accounts in the README can log in with the right role, and restarting does not duplicate them |
| `ScenarioTest` | A full playthrough, XP, replays, simultaneous submits, two users kept apart |
| `LessonTest` | Quick checks and retries |
| `LeakTest` | No response holds answers, feedback or hints that were not earned |
| `AcceptanceTest` | The spec's "Done when" list with the real content, and every scenario played to the end from its content file |
| `frontend/src/**/*.test.*` | Keyboard use, chat grouping, harmless Markdown, error handling, returning to the right page after log in |
| `frontend/e2e` | Scenario 001 in a real browser with only a keyboard, plus accessibility and policy checks |

The Java tests start PostgreSQL through Testcontainers, so Docker must be running.

**CI** runs on every pull request: `content`, `backend`, `frontend`, `end-to-end` (builds the images, plays the scenario, scans both images) and `security` (dependencies, secrets, configuration).

---

## 8. Frontend

React 19, TypeScript, Vite, React Router; plain CSS, no component library.

- `api/client.ts`: one `request()` that adds the CSRF header, parses `ApiError`, and redirects to log in on 401. `api/types.ts` mirrors the Java views.
- `pages/`: `LandingPage` (`/`, for visitors), `AccountPage` (log in and register), `HomePage` (`/scenarios`, the dashboard), `ScenarioPage`, `LessonsPage`, `LessonPage`, `ProgressPage`, `NotFoundPage`.
- `components/`: `Layout`, `ChatPanel`, `EvidencePanel`, `StepForm`, `ChoiceInput`, `SpotBugInput`, `OrderStepsInput`, `LessonContent`, `QuickCheck`, `LevelBar`, `StepMeter`, `Markdown`, `HowItWorks`, `ChatMessage`, `PublicHeader`, `AppHeader`, and the shared parts in `ui/` (`Button`, `Card`, `Alert`, `Field`, `PasswordField`, `Badge`, `ProgressBar`, `LoadState`, `Tabs`, `BackLink`).
- `styles/tokens.css` holds every colour, font, size and distance. `tokens.test.ts` refuses raw values in any other stylesheet. `styles/base.css` sets the defaults for plain elements, and each component has its own stylesheet next to it.
- `LandingPage` lets a visitor play the start of scenario 001. `landingScenario.ts` repeats two of its questions with their answers, its final message, and the title and skill of every scenario, because the API shows scenarios only to people who are logged in. A test keeps the text equal to the content files. Its parts are in `components/landing/`: `CustomerScreen`, `TryScenario` and `ScenarioList`.
- `ChatPanel` fills the left side of the scenario screen. It has a tab for the group chat, then one per character who has messaged the learner, and shows the open chat with names, roles and bubbles.
- `toConversations(messages, revealedHints)` is a pure function that groups the API data into threads, so it is easy to unit test.
- A new hint opens that character's personal chat and is announced to screen readers. Conversations can be switched by keyboard.
- `OrderStepsInput` uses Move up and Move down buttons, so the keyboard works with no drag library.
- `Markdown` uses `react-markdown` with `rehype-sanitize`, as set out in section 5, and `remark-gfm` for tables.
- `HowItWorks` explains the scenario screen in a dialog that opens from the question mark next to the title.
- Below 60rem the scenario screen shows the chat, the evidence or the task, one at a time. A new scenario starts with the chat, and one that was started opens at the task.
- When several requests get a 401 together, only the first one moves the visitor to log in, so the app still knows which page to return to.
- Vite proxies `/api` in development and nginx does in production, so everything is same-origin and needs no CORS.

---

## 9. What to learn, in reading order

1. **`content`**: records, sealed interfaces, pattern-matching `switch`, Jackson polymorphism, failing fast at startup.
2. **`V1__create_schema.sql`**: how constraints protect data when code has bugs.
3. **`account`**: the filter chain, sessions versus tokens, CSRF, session fixation, BCrypt.
4. **`XpRules` and `Grader`**: pure logic apart from Spring, so tests are fast and simple.
5. **`ScenarioService.answer`**: transactions, row locks, idempotency. Read it beside its concurrency test.
6. **`ScenarioViewMapper`**: why internal models and API responses are separate types.
7. **Tests**: when to use plain JUnit, MockMvc and Testcontainers.
