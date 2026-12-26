# REST APIs module: roadmap and plan

Status: **lessons 1 to 4 and seven scenarios are built** (2026-12-26). The sources are in
[rest-apis-sources.md](rest-apis-sources.md).

## 1. Where the module stood before

This section describes the module before this project.

- A lesson is a JSON file (id, module, title, order, quick check) plus a Markdown file in `content/backend/lessons`.
- The API reads and validates both at startup. The web app renders the Markdown, then the quick check.
- The module had one lesson, `http-status-codes`: 17 lines and two questions. Scenario 001 required it after its first step.

**What that lesson covered:** 2xx, 4xx and 5xx, eight codes, one error body, and naming expected errors.

**What it lacked:** 1xx and 3xx, the confusing pairs, related headers, Problem Details, a way to choose a code, full
request and response examples, sources, and explanations for its questions.

**What the app could not do:**

| Gap | Effect on these lessons |
|---|---|
| Markdown tables were not supported | Method and status code comparisons would have shown as raw text |
| The quick check never explained an answer | "Questions with explained answers" was not possible |
| The lesson list showed titles only | Learners could not see the recommended order |

## 2. Roadmap

Lessons 1 to 4 are this project. The rest are proposals. The topics come from comparing the
[Microsoft](https://learn.microsoft.com/en-us/azure/architecture/best-practices/api-design),
[Google](https://google.aip.dev/general) and [Zalando](https://opensource.zalando.com/restful-api-guidelines/) API
guidelines, the [OWASP API Security Top 10](https://owasp.org/API-Security/editions/2023/en/0x11-t10/) and the IETF
documents in section 6. The order is our own judgment.

| # | Lesson | Needs | Status |
|---|---|---|---|
| 0 | HTTP basics: messages, methods, headers | None | Proposed |
| 1 | Resource-oriented design | Basic HTTP and JSON | **Built** |
| 2 | HTTP status codes | 1 | **Built** (rewritten) |
| 3 | Statelessness | 1, 2 | **Built** |
| 4 | Idempotency | 1, 2 | **Built** |
| 5 | Caching | 2, 3, 4 | Proposed |
| 6 | Partial updates and concurrent edits | 2, 4 | Proposed |
| 7 | Large collections: pagination and bulk work | 1, 4 | Proposed |
| 8 | Authentication, authorization and API security | 2, 3 | Proposed |
| 9 | Rate limits, timeouts and retries | 2, 4 | Proposed |
| 10 | Long-running work and webhooks | 2, 4 | Proposed |
| 11 | Versioning and retiring APIs | 1, 2 | Proposed |
| 12 | Describing and testing APIs with OpenAPI | 1, 2 | Proposed |

Until lesson 0 exists, lesson 1 says what a reader should know about HTTP before starting.

## 3. The four lessons

Every lesson follows the same shape: objectives and prerequisites, a realistic problem, concepts from basic to advanced,
worked HTTP examples, trade-offs, common mistakes and edge cases, summary, exercises with explained answers,
references. The examples share one payments API, matching the story in scenario 001.

### Lesson 1: Resource-oriented design (`resource-oriented-design`)

**Objectives:** tell a resource from its representation; design URIs for collections, items and relationships; map
operations to methods; handle actions that are not CRUD; place an API on the Richardson model.

1. Problem: an API of `/doPayment` and `/getPaymentList2`
2. Resources, identifiers and representations
3. Collections and items; naming; when nesting helps and when it hurts
4. Mapping methods, including `QUERY`
5. Actions such as refund or cancel: a new resource, a state change, or a custom method
6. Filtering, sorting, and offset versus cursor pagination
7. Content negotiation
8. Hypermedia, the Richardson Maturity Model, and what Fielding's REST requires
9. Anti-patterns

### Lesson 2: HTTP status codes (`http-status-codes`)

**Objectives:** choose a code and defend the choice; separate the confusing pairs; send the headers a code calls for;
return errors that both programs and people can use.

1. **The essentials:** a short opening section that is enough to continue scenario 001
2. The five classes, and how clients treat a code they do not know
3. The codes APIs commonly use, class by class
4. Pairs: 401/403, 400/422, 301/308, 302/307, plus 404/410, 409/412 and 502/503/504
5. Headers: `Location`, `Retry-After`, `Allow`, `WWW-Authenticate`
6. Error bodies with Problem Details, compared with a simple `code` and `message`
7. A decision path for choosing a code
8. Mistakes: 200 with an error inside, 500 for expected cases, leaking internals or the existence of a resource

### Lesson 3: Statelessness (`statelessness`)

**Objectives:** state the constraint precisely; separate application state from resource state; compare sessions and
tokens honestly; plan for revocation.

1. Problem: users are logged out whenever a second server is added
2. The constraint, and the gains and costs Fielding gives for it
3. Application state versus resource state
4. Sessions, shared session stores, opaque tokens and JWTs, and which of them are stateless
5. Authentication on every request; bearer token risks
6. Revocation: short lifetimes, refresh tokens, deny lists, and the state each brings back
7. Scaling, caching and failure recovery
8. When server-side sessions are the better choice. Pagtuon itself uses them, in the memory of one server

### Lesson 4: Idempotency (`idempotency`)

**Objectives:** separate safe from idempotent; predict what a retry does for each method; design an endpoint that
survives retries; prevent lost updates.

1. Problem: a payment times out. Did it go through?
2. Safe versus idempotent, and why the response may differ between attempts
3. Each method in turn, including why `PATCH` is not guaranteed to be idempotent
4. When a client may retry by itself; backoff
5. Idempotency keys: storage, scope, expiry, simultaneous duplicates, different payload, crash halfway
6. Conditional requests with `ETag`, `If-Match` and `If-None-Match`
7. Limits: idempotent is not "exactly once", and side effects such as emails

### Scenarios

Seven scenarios use these lessons, and each lesson has at least one. Their order, difficulty and sources are in
[scenarios.md](../scenarios.md).

## 4. Changes to the code

| Files | Change |
|---|---|
| `content/backend/lessons/` | Three new JSON and Markdown pairs; `http-status-codes` rewritten and moved to order 2 |
| `content/backend/scenarios/` | Six new scenarios, `002` to `007`. Scenario 001 has two more steps |
| `Scenario.java`, `Difficulty.java`, `ContentValidator.java`, `TrackController.java`, `HomePage.tsx` | A required difficulty for each scenario, shown in the list |
| `frontend/package.json`, `Markdown.tsx`, `styles.css` | Add `remark-gfm` for tables, with styles that work on phones. The sanitizer stays |
| `QuizQuestion.java`, `ContentValidator.java` | A required `explanation` for each question |
| `QuizResult.java`, `LessonService.java`, `types.ts`, `QuickCheck.tsx` | Show explanations **only after passing**. A failed attempt still says only which answers are wrong |
| `LessonsPage.tsx` | Number the lessons in each module |
| `HowItWorks.tsx` | "A short lesson" stopped being true, so it was reworded |
| `App.tsx`, `App.test.tsx` | Not planned: a fix for a log in bug that testing found (see the changelog) |
| Java tests and fixtures, `journey.spec.ts` | Add `explanation` to fixtures and update hard-coded quiz answers. New tests for tables, explanations and leaks |
| `docs/architecture.md`, `README.md` | Update the lesson model and link to this folder |
| `docs/lessons/` | This file, plus `rest-apis-sources.md` with a source log per lesson |

No database change is needed. Lesson ids stay the same, so learners who passed `http-status-codes` keep their pass.

## 5. Decisions

| Decision | Reason |
|---|---|
| Open every lesson with "The essentials" | Scenarios require a lesson halfway through the story, and a full lesson is long to meet there. The quick check still has to be passed |
| Test only "The essentials" in the quick check; put harder questions in the exercises | Otherwise a beginner is stuck in the scenario until they finish the whole lesson |
| Add two scenarios, for statelessness and idempotency | Asked for after approval. Both are failures that people notice, which suits a workplace story |
| Add four more scenarios and a difficulty label | Asked for later. Now every lesson has a scenario, and lessons 2 to 4 have two |
| Order scenarios from easy to hard | A beginner meets single causes first and combined causes last |
| Keep the ids of scenarios that moved | Progress is saved under the id |
| Keep XP at 100 for every difficulty | The label informs. It doesn't change the rules for levels |
| Put exercises, with their explained answers after them, in the Markdown | They are practice and do not count towards passing, so nothing needs hiding |
| Do not lock lessons in order | Prerequisites are advice. Scenario 001 already opens lesson 2 directly |
| Cite inline with links to the exact section | Readers can check a claim in one click |
| Keep `422` for a low balance, as scenario 001 teaches, and say that APIs disagree | No standard gives one right answer. `500` is the only choice the lesson rules out |
| Give each lesson two research passes: standards, then practice | It keeps what a standard requires apart from what companies do |
| Write the lessons directly from the research notes | The research tool can also write a separate report, which would only have repeated them |

## 6. Research

Each lesson gets its own research pass, including status codes. Every cited page is opened and read. Each lesson says
whether a point is **required by a standard**, **recommended**, or **only convention**.

Status checked with the RFC Editor, IANA and the IETF Datatracker on 2026-12-26:

| Source | Status | Mainly for |
|---|---|---|
| RFC 9110, HTTP Semantics | Internet Standard | All four |
| RFC 9111, HTTP Caching | Internet Standard | 3 |
| RFC 3986, URI syntax | Internet Standard, updated by 7320 and 8820 | 1 |
| RFC 9457, Problem Details | Proposed Standard | 2 |
| RFC 6585, extra status codes | Proposed Standard | 2, 4 |
| RFC 5789, `PATCH` | Proposed Standard | 1, 4 |
| RFC 10008, `QUERY` | Proposed Standard, registered as safe and idempotent | 1, 4 |
| RFC 6750, 7009, 7519 | Proposed Standards; 6750 and 7519 have updates | 3 |
| RFC 8725, 9700 | Best Current Practice | 3 |
| `Idempotency-Key` header, draft 09 (2026-11-21) | **Draft**, expires 2027-05-25 | 4 |
| Fielding's dissertation, chapter 5 | Primary source for REST, not a standard | 1, 3 |
| Google, Microsoft, Stripe, Zalando, MDN, Fowler | Convention or reference | All four |

Two details that older material gets wrong: `QUERY` is now a published RFC, while `Idempotency-Key` is still a draft.

## 7. Verification

All of these passed on 2026-12-26.

1. **Content:** `RealContentTest` passes, and it checks the module's four lessons and their order.
2. **Code:** all backend and frontend tests and the production build pass.
3. **Browser:** each lesson opens on desktop and phone, tables included, with accessibility checks. All seven
   scenarios can be finished, the first one by keyboard.
4. **Links:** a script requests every link and checks that each `#section` exists on its page.
5. **Examples:** a script parses every JSON body and checks each status code and method against the IANA registries. Header
   rules are checked by hand against the RFC.
6. **Claims:** a final pass compares every statement about a standard with the cited section.

## 8. Order of work

1. Tables and explanations in the app, with tests
2. For each lesson in order: research, source log, writing, claim check
3. Exercises and quick checks, then a consistency pass across all four
4. The scenarios, using only what their lessons teach
5. Full verification, then the documentation and changelog

## 9. Changelog

| Date | Change |
|---|---|
| 2026-12-26 | Roadmap and plan proposed, then approved |
| 2026-12-26 | Two scenarios added to the plan |
| 2026-12-26 | Tables and quick check explanations added to the app; lessons are numbered in the list |
| 2026-12-26 | Lessons 1, 3 and 4 written; lesson 2 rewritten and moved from order 1 to order 2 |
| 2026-12-26 | Scenarios 002 and 003 added |
| 2026-12-26 | Claim check: two wordings in lessons 2 and 3 made less absolute, and a wrong statement about Pagtuon's own sessions corrected |
| 2026-12-26 | Accessibility check: empty table headings filled in |
| 2026-12-26 | Fixed: after logging in, a new visitor could be sent back to the log in page. It happened when two requests were refused one after the other |
| 2026-12-26 | Difficulty label added to scenarios |
| 2026-12-26 | Scenarios about logins and double charges deepened and renumbered 003 and 004; scenario 001 deepened |
| 2026-12-26 | Four scenarios added: vanishing payees, someone else's balance, missing QR codes, and one balance spent twice |
| 2026-12-26 | Lesson 2 explains `404` against "could not check"; lesson 4 explains simultaneous requests |
