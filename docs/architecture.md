# Pagtuon MVP: implementation plan (backend first)

## Context

Pagtuon teaches backend engineering through workplace scenarios. The build spec fixes the scope, API, database and build order. This plan turns it into concrete classes and methods, and doubles as a study guide, so each part says how it works and why.

**Pace you chose:** I build steps 1 to 5 (the whole backend), tests passing at each step, then stop so you can study and try the API. Steps 6 and 7 follow on your go-ahead.
**Hints you chose:** available at any time. After two wrong answers the screen actively suggests one.

**Starting point.** The folder holds an untouched Spring Initializr project: `com.kyle.demo`, Spring Boot 4.2.1 (the current release), Java 25, not yet a git repository. Docker is running.

---

## 1. Architecture

```
Browser ──> web (nginx: React files, proxies /api) ──> api (Spring Boot) ──> db (PostgreSQL)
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

- **Content format:** each message gets one optional field, `channel`: `group` (default) or `direct`. The spec's scenario 001 file stays valid word for word, and all four of its messages appear in the group chat, including the one from Aling Nena, the customer. Moving a message to a personal chat is a one-word content edit.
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
| `common` | Error type and handler (my one addition to the spec's tree) | none |

Controllers in `scenario` and `progress` also use `account.CurrentUser` to learn who is calling. No arrow points backwards, so each package can be read after the ones it depends on.

I am using plain controller → service → repository layers, not hexagonal ports and adapters. The spec's tree has four flat packages, and ports with a single implementation would add files without benefit.

---

## 2. Repository layout

```
pagtuon/
  backend/     pom.xml, mvnw, .mvn/, Dockerfile, src/
  frontend/    (steps 6 and 7)
  content/backend/lessons/ and scenarios/
  docs/architecture.md     this plan, kept for study
  docker-compose.yml   .env (ignored)   .env.example   .gitignore   .dockerignore
  .github/workflows/ci.yml
```

**Changes to the generated project**
- Move it into `backend/` and rename `com.kyle.demo` to `com.pagtuon` (`PagtuonApplication`).
- Delete `compose.yaml` and `HELP.md`. Docker prefers `compose.yaml` over `docker-compose.yml`, so keeping both would run the wrong file.
- Remove dependencies the spec has no use for: Thymeleaf, Spring Cloud Gateway, Data JDBC, REST Docs, Asciidoctor, Docker Compose support, Lombok. Records and short constructors replace Lombok.
- Add: `starter-validation`, `starter-actuator` (health check only), `caffeine` (rate-limit counters).
- Pin `postgres:18-alpine` in place of `latest`.
- Run `git init`, then make one local commit per build step. Nothing is pushed.

### Secrets and `.env`

One `.env` file at the repository root holds local settings. It is used everywhere and never committed.

**Hidden**
- `.gitignore` excludes `.env` and `.env.*`, but keeps `!.env.example`. It is in place before the first `git add`, so `.env` never enters the history.
- `.dockerignore` excludes the same files, so secrets are not copied into images.
- `.env.example` is committed with the variable names and an empty password.
- Before each commit I check that `git check-ignore .env` matches and that `git ls-files` lists no `.env`.

**Integrated**
- Docker Compose reads `.env` by itself. A missing password stops it with a clear message: `${POSTGRES_PASSWORD:?copy .env.example to .env}`.
- Spring Boot reads the same file when run from IntelliJ or Maven, through `spring.config.import` with `optional:file:.env[.properties]` and `optional:file:../.env[.properties]`. Real environment variables take priority, which is what production will use.
- Tests need no `.env`, because Testcontainers supplies the database connection. CI writes a throwaway `.env` with a random password.
- There is no `.env` in the project today. In step 1 I create one with a random local password. If you add your own first, I leave its values alone and only tell you which names are missing.

Variables: `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `SESSION_COOKIE_SECURE`, `CONTENT_PATH`.

---

## 3. Backend classes

### 3.1 `common`

| Class | Role |
|---|---|
| `ApiException(HttpStatus status, String code, String message)` | Thrown by services for every expected failure |
| `ApiError(String code, String message)` | The error body |
| `ApiExceptionHandler` (`@RestControllerAdvice`) | Maps `ApiException`, validation errors and malformed JSON to `ApiError`. Unexpected exceptions are logged and return a generic 500 |

This is the same lesson scenario 001 teaches: name expected cases, log unexpected ones, hide internals.

### 3.2 `content`

**Model (records)**
- `Lesson(id, module, title, order, body, quickCheck)`, `QuizQuestion(id, question, choices, answer)`
- `Scenario(id, track, title, skill, lessonId, lessonAfterStep, xp, messages, evidence, start, steps)` with `Step step(String id)`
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
| `ContentCatalog` | `scenario(id)`, `scenarios()`, `previousOf(id)`, `lesson(id)`, `lessons()` | Immutable lookup. Unknown id throws a 404 `ApiException` |
| `ContentConfig` | `@Bean ContentCatalog` | Loads at startup; an `InvalidContentException` stops the application |

**Validation rules**
- Required fields present; ids unique; lesson id matches its file name; Markdown body exists inside the lessons folder; no duplicate order within a module.
- `quickCheck` is not empty, and each `answer` is within range.
- `xp` is 100; `lessonId` exists; `lessonAfterStep` exists and is not the last step.
- `start` and every `next` exist; the chain ends, has no loops and reaches every step.
- At most three hints, each with `from` and `text`; evidence type is log, ticket or code; message channel, when given, is group or direct.
- choice: unique ids, at least one correct, feedback on every choice. spot_bug: `correctLine` within `lines`. order_steps: `correctOrder` lists each item exactly once.

**Scenario order** comes from the file name prefix (`001-`), since the schema has no order field.

### 3.3 `account`

| Class | Methods | Role |
|---|---|---|
| `User`, `UserRepository` | `findByEmail` | JPA entity and lookup |
| `CurrentUser` | implements `UserDetails`; `id()` | What the session stores; injected with `@AuthenticationPrincipal` |
| `AccountUserDetailsService` | `loadUserByUsername(email)` | Lets Spring Security find users |
| `AccountService` | `UserView register(RegisterRequest)` | Normalises email, hashes the password, saves. A unique violation becomes 409 `EMAIL_TAKEN` |
| `AuthController` | `csrf`, `register`, `login`, `logout` | HTTP only |
| `SecurityConfig` | `securityFilterChain`, `passwordEncoder`, `authenticationManager`, `sessionAuthenticationStrategy` | Deny by default; JSON 401 and 403 responses |
| `RateLimitFilter` | `doFilterInternal` | Fixed-window counters per IP in Caffeine; returns 429 `RATE_LIMITED` |

**Roles:** `enum Role { USER, ADMIN }`, stored in `users.role`.

| Role | Gets it by | Can do in the MVP |
|---|---|---|
| `USER` | Registering; always the default | Everything in the spec, on their own progress only |
| `ADMIN` | A database update, documented in `docs/architecture.md` | The same as a user, plus access to `/api/admin/**`, which has no endpoints yet |

- `RegisterRequest` has no role field, and a request that sends one is still registered as `USER`, so nobody can make themselves an admin.
- `CurrentUser.getAuthorities()` returns `ROLE_USER` or `ROLE_ADMIN`. `SecurityConfig` restricts `/api/admin/**` to admins, so later admin features are protected from the start.
- `UserView(id, email, displayName, role)` tells the web app the role. The server never relies on the web app to enforce it.
- An admin cannot read or change another user's progress. The spec forbids it and defines no exception.
- A role change takes effect at the next log in, because the session holds the role.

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
- Limits are properties: per IP, log in 10 per minute and registration 5 per hour; per account, 10 failed log ins in 15 minutes. nginx overwrites `X-Forwarded-For`, so clients cannot forge an address.
- Sessions and counters live in memory: a restart signs everyone out, and this suits one API instance.

### 3.4 `progress`

| Class | Methods | Role |
|---|---|---|
| `ScenarioProgress` | `advanceTo(stepId)`, `complete(xp, startStep)`, `isCompleted()` | Entity that guards its own state changes |
| `ScenarioProgressRepository` | `insertIfAbsent(...)`, `findForUpdate(...)`, `sumXp(userId)` | `ON CONFLICT DO NOTHING`, then `SELECT … FOR UPDATE` |
| `QuizPass`, `SkillEarned` and repositories | `insertIfAbsent` | Repeating the action is harmless |
| `XpRules` | `hintCost(level)`, `scenarioXp(totalHintCost)`, `level(totalXp)` | Pure functions: 10/15/25, `max(50, 100 - cost)`, `1 + xp / 300` |
| `ProgressService` | `lockOrStart`, `status`, `requireUnlocked`, `complete`, `summary` | Rules on position and unlocking |
| `QuizService` | `QuizResult submit(userId, lessonId, answers)`, `hasPassed(userId, lessonId)` | Grades quick checks |
| `LessonController`, `ProgressController` | the `/api/lessons` and `/api/me/progress` endpoints | |

`QuizResult` returns only `passed` and `wrongQuestionIds`. Missing or unknown question ids give 400.

### 3.5 `scenario`

| Class | Methods | Role |
|---|---|---|
| `Attempt`, `HintUsage` and repositories | `countWrongSinceLastCorrect`, `sumCost` | History and hint costs. `answer_json` is `jsonb` |
| `Grader` | `Grade grade(Step, AnswerRequest)` | Pure logic, one `switch` over the sealed type. Returns `Grade(correct, feedback)`; a malformed answer gives 400 |
| `ScenarioService` | `view`, `answer`, `revealHint` | The use cases; each write is one transaction |
| `ScenarioViewMapper` | `ScenarioView toView(...)` | The **only** place content becomes a response |
| `ScenarioController`, `TrackController` | the scenario and track endpoints | |

**Request and responses**
- `AnswerRequest(stepId, choiceId, line, order)`: exactly the one field matching the step type must be set.
- `AnswerResult(correct, feedback, xpEarned, nextStepId)`
- `HintView(stepId, level, from, text, cost)`, shown as a personal message from `from`
- `MessageView(from, role, text, channel)`
- `ScenarioView(id, title, skill, xp, status, messages, evidence, currentStep, revealedHints, requiredLessonId)`
- `StepView` holds id, type, question and choices (id and text), lines or items, plus `hintsRemaining`, `nextHintCost`, `nextHintFrom` (who to message; the name only, never the text) and `suggestHint` (true after two wrong answers).
- `revealedHints` covers the whole scenario, in the order revealed.
- order_steps items use a shuffle seeded by user, scenario and step, so they do not jump around on reload.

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
      has next     → progress.advanceTo(next)
      last step    → progress.complete(): XP from hint_usage, skill row
```

**Double submit of the last answer.** Both requests reach step 4 and one waits. The first awards XP and commits. The second then reads the updated row, no longer matches the current step and gets 409. The lock query must be the first read of that row in the transaction, otherwise Hibernate would return a stale cached copy.

**Hints** use the same guards and lock, then insert the next level into `hint_usage`; its unique constraint is the backstop. No hint left gives 409 `NO_MORE_HINTS`.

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
| **A02 Security misconfiguration** | Security headers, including `Referrer-Policy` and `Permissions-Policy`. Actuator exposes health only and nginx does not proxy it. No stack traces in errors. Containers run as non-root. The database port binds to `127.0.0.1` only |
| **A03 Supply chain failures** | Dependabot; `npm ci` with a lockfile; Trivy scans dependencies and images in CI and fails on fixable high or critical findings. GitHub Actions are pinned to commit SHAs with read-only permissions |
| **A04 Cryptographic failures** | BCrypt at cost 12. Secrets only in `.env` or the environment. Secure cookies. HTTPS and HSTS are set up when a host is chosen |
| **A05 Injection** | Bound parameters for all SQL, never string building. Validated request records with length limits. Lesson file paths cannot leave the lessons folder. XSS as above |
| **A06 Insecure design** | Answers are never in response types. Grading and XP are server only. Row lock and unique constraints prevent double awards |
| **A07 Authentication failures** | Limits per IP and per account. Same message and similar timing for unknown email and wrong password. New session id at log in, session destroyed at log out, 2-hour idle timeout |
| **A08 Integrity failures** | Strict JSON with a fixed list of step types and no open-ended deserialization. Content validated in CI and at startup. Flyway checksums detect edited migrations |
| **A09 Logging and alerting failures** | `SecurityEventLogger` records log ins, failures, rate limits and refused access as structured JSON, which also blocks forged log lines. Passwords, tokens, session ids, emails and answers are never logged. Alerting waits for a host |
| **A10 Exceptional conditions** | One error handler with generic 500s. Failures roll back the transaction and refuse access. Request bodies are capped at 64 KB and transactions at 10 seconds |

**Classes this adds:** `LoginAttemptLimiter` (`requireAllowed(email)`, `recordFailure`, `reset`) allows 10 failures per account in 15 minutes, alongside the per-IP `RateLimitFilter`. `SecurityEventLogger` lives in `common`. Both are called from `AuthController` and the security handlers.

### Accepted limits in the MVP

- No multi-factor sign-in, email verification, password reset or breached-password check. None is in the spec; I recommend the last three before a public launch.
- `EMAIL_TAKEN` reveals that an account exists. Avoiding that needs email verification, so registration is rate limited instead.
- Someone could briefly block another person's log in by failing 10 times on their email. The block lasts at most 15 minutes and does not affect sessions already open.

### Security tests

| Step | Tests |
|---|---|
| 1 | Errors contain no stack trace; only the health check is exposed |
| 2 | Path traversal in a lesson `body`, unknown step types and unknown fields are rejected |
| 3 | CSRF, session fixation, cookie flags, headers, both rate limits, equal log in errors, SQL injection strings treated as plain text, no secrets in captured logs |
| 4 and 5 | Cross-user access, locked scenarios, leak test, oversized and malformed bodies |
| 6 and 7 | `<script>`, `onerror` and `javascript:` payloads in Markdown, chat text and display names do not run; Playwright confirms the policy header and no violations in normal use |

Before each review stop I also run a security review of the full code and fix what it finds.

---

## 6. Decisions where the spec is silent

| Gap | Decision |
|---|---|
| Starting a scenario | The first answer or hint creates the row; GET never writes |
| Replays have no endpoint | On completion the current step returns to `start` and status stays done. Answering again is a replay. Finishing it returns `xpEarned: 0`; its hints cost 0 |
| Waiting for the quick check | GET returns `currentStep: null` and `requiredLessonId` |
| Lesson passed earlier from the lesson list | It counts; the learner is not asked again |
| Registering | Returns the user only, as the spec's table says; the web app then logs in |
| Role values | `USER` and `ADMIN`, as you decided. No admin screens or endpoints, since the spec leaves the admin editor out of the MVP |
| Extra statuses | 429 for rate limits; 409 also for `EMAIL_TAKEN`, `LESSON_REQUIRED`, `NO_MORE_HINTS` |
| Two quick hint requests | Reveal two hints, since the body has only `stepId`. The button is disabled while a request runs |
| No order_steps content exists | Tested with fixtures under `src/test/resources`; no lesson content invented |
| Lessons 2 to 5 | Not built. I have not seen the overview tab, and their content is unwritten |

---

## 7. Build order and tests

Each step ends with its tests passing and one commit.

| Step | Build | Proof |
|---|---|---|
| 1 | Restructure, `docker-compose.yml` (db and api), backend Dockerfile, V1 migration, `common`, CI | Application starts on Testcontainers PostgreSQL; health check is up in Compose |
| 2 | `content` package and the lesson 1 files copied exactly from the spec | `RealContentTest` loads `content/`; one failing fixture per validation rule; startup fails on a broken file |
| 3 | `account` package | Register, log in, log out, 401 when signed out, 403 without CSRF, session id changes, cookie flags, 429; new accounts are always `USER` even if the request sends `ADMIN`; `/api/admin/**` gives a user 403 and lets an admin through (404, as nothing is there yet) |
| 4 | `scenario` package and the scenario half of `progress` | `GraderTest` and `XpRulesTest` (plain JUnit); full HTTP playthrough; locking with a two-scenario fixture; **50 XP after three hints**; **two threads submit the last answer, XP awarded once**; **two users stay isolated**; messages default to the group channel, a `direct` fixture message keeps its channel, and hints from earlier steps stay in the history |
| 5 | Lessons, quick checks, progress summary | Quiz gate blocks `spot` until passed; **leak test** searches raw JSON from every endpoint for answer fields, feedback and unrevealed hints |
| — | **Stop here for your review** | Walkthrough and commands to try the API |
| 6 | React screens | Vitest component tests |
| 7 | Progress page, Playwright test, production images | Full acceptance list |

Until step 5 adds the quiz endpoint, step 4 tests insert quiz passes directly through the repository.

**CI jobs:** `content` (`RealContentTest`), `backend` (`mvnw verify`) and `images` from step 1 or 2; `security` (Trivy scan) from step 1; `frontend` and `e2e` join in steps 6 and 7. I check the workflow with `actionlint`, but it runs for real only once you push to GitHub.

---

## 8. Frontend outline (steps 6 and 7)

React 19, TypeScript, Vite, React Router; plain CSS, no component library.

- `api/client.ts`: one `request()` that adds the CSRF header, parses `ApiError`, and redirects to log in on 401. `api/types.ts` mirrors the Java views.
- `pages/`: `LoginPage`, `RegisterPage`, `HomePage`, `ScenarioPage`, `LessonsPage`, `LessonPage`, `ProgressPage`.
- `components/`: `RequireAuth` (uses `/api/me/progress` to test the session), `ChatPanel`, `ConversationList`, `ChatThread`, `AskForHint`, `EvidencePanel`, `StepForm`, `ChoiceInput`, `SpotBugInput`, `OrderStepsInput`, `QuickCheck`, `Markdown`.
- `ChatPanel` fills the left side of the scenario screen. `ConversationList` shows the group chat first, then one personal chat per character who has messaged the learner. `ChatThread` shows names, roles and message bubbles.
- `toConversations(messages, revealedHints)` is a pure function that groups the API data into threads, so it is easy to unit test.
- A new hint opens that character's personal chat and is announced to screen readers. Conversations can be switched by keyboard.
- `OrderStepsInput` uses Move up and Move down buttons, so the keyboard works with no drag library.
- `Markdown` uses `react-markdown` with `rehype-sanitize`, as set out in section 5.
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

---

## 10. Verification

**After step 5**
1. `cd backend; .\mvnw.cmd verify` passes, using real PostgreSQL through Testcontainers.
2. Run `docker compose up --build` with the local `.env`; database and API become healthy. The API also starts from Maven using the same file, and `git status` never shows `.env`.
3. Play scenario 001 over HTTP: register, log in, answer `diagnose`, get 409 on `spot`, pass the quiz, use three hints on `fix`, finish with 50 XP.
4. Break a content file on purpose: `RealContentTest` fails and the API refuses to start. Then restore it.

**After step 7**: Playwright runs the same journey in a browser against Compose, using the keyboard, and every "Done when" item is checked off with its evidence.
