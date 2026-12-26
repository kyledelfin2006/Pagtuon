# Scenarios: order, difficulty and sources

Seven scenarios are built (2026-12-26). They unlock in file order, from easy to hard, and each earns up to 100 XP.

| File | Id | Story | Lesson | Difficulty |
|---|---|---|---|---|
| `001-something-went-wrong` | `backend-001` | A low balance is reported as a server error | HTTP status codes | Beginner |
| `002-vanishing-payees` | `backend-004` | A chat app's link preview deletes saved payees | Resource-oriented design | Beginner |
| `003-logged-out-again` | `backend-002` | Customers are logged out at random after a second server is added | Statelessness | Intermediate |
| `004-charged-twice` | `backend-003` | A reply is lost, the app retries, and the customer pays twice | Idempotency | Intermediate |
| `005-someone-elses-balance` | `backend-005` | A CDN hands one customer's balance to another | Statelessness | Intermediate |
| `006-missing-qr-codes` | `backend-006` | A storage timeout is sent as `404`, and the CDN keeps repeating it | HTTP status codes | Advanced |
| `007-spent-twice` | `backend-007` | Two withdrawals at the same moment spend one balance | Idempotency | Advanced |

The number in the file name sets the order. The id never changes, because progress is saved under it. That is why the
two numbers differ for some scenarios.

## How difficulty is decided

The label is for one kind of learner: someone who can read simple code, has had the lessons up to this point, and has
never been on call. Score each factor from 0 to 2 and add them up.

| Factor | 0 | 1 | 2 |
|---|---|---|---|
| **New knowledge** | Nothing new | One new idea, taught in the scenario | Two or more, or combined with another topic |
| **Causes** | One, with its effect beside it | One, with its effect somewhere else | Two or more that must combine |
| **Evidence** | One piece points to the cause | Two must be combined, or one is irrelevant | Three or more, or some support a wrong theory |
| **Chain** | Steps stand alone | Some need an earlier conclusion | Most do, or an early theory must be dropped |
| **Openness** | One answer follows from a rule | The best answer depends on a stated condition | Several are defensible |
| **Guidance** | Says where to look and for what | Says what to find, not where | The learner decides what to check |

- **Beginner:** 0 to 3. **Intermediate:** 4 to 7. **Advanced:** 8 to 12.
- A 2 for new knowledge or causes can't be beginner.
- Advanced needs a 2 for causes or openness.
- Length and hints don't count.

| Scenario | New | Causes | Evidence | Chain | Openness | Guidance | Total |
|---|---|---|---|---|---|---|---|
| 001 Something went wrong | 1 | 0 | 1 | 0 | 1 | 0 | 3 |
| 002 The vanishing payees | 1 | 1 | 1 | 0 | 0 | 0 | 3 |
| 003 Logged out again | 1 | 1 | 1 | 1 | 1 | 1 | 6 |
| 004 Charged twice | 1 | 2 | 1 | 1 | 1 | 1 | 7 |
| 005 Someone else's balance | 1 | 1 | 2 | 1 | 0 | 1 | 6 |
| 006 The missing QR codes | 1 | 2 | 2 | 2 | 1 | 1 | 9 |
| 007 One balance, spent twice | 2 | 2 | 1 | 1 | 1 | 1 | 8 |

**How far to trust this:** research on problem difficulty supports looking at things like
[breadth of knowledge, complexity and structure](https://doi.org/10.7771/1541-5015.1080). The scale, equal weights,
limits and scores are our own judgement, by one author, and untested. Have a second person score new scenarios. When
there is usage data, compare the labels with how often learners answer correctly at the first try without hints.

## What is real and what is invented

Every company, person, log and line of code is fictional. Some stories follow a real incident. The pages below were
opened and checked on 2026-12-26.

| Scenario | Real case | What it shares with the story |
|---|---|---|
| 001 | None used | The teaching case from the original specification |
| 002 | [Google Web Accelerator, 2005](https://signalvnoise.com/archives2/google_web_accelerator_hey_not_so_fast_an_alert_for_web_app_designers), told by 37signals | A program that opened links in advance deleted pages. "Are you sure?" pop-ups didn't stop it |
| 002, last step | [Supabase documentation](https://supabase.com/docs/guides/auth/auth-email-templates) | Email scanners open links and use up the ones that work only once |
| 003 | None found | No company's own report of exactly this was found |
| 004 | None found | No company's own report that blames a missing or ignored idempotency key was found |
| 005 | [Railway, 2026](https://blog.railway.com/p/incident-report-march-30-2026-accidental-cdn-caching) and [Zulip, 2021](https://blog.zulip.com/2021/03/20/zulip-cloud-security-incident/) | A CDN served answers meant for one user to others. The causes were CDN settings, not a wrong header as in the story |
| 006 | [Node.js website, 2023](https://nodejs.org/en/blog/announcements/node-js-march-17-incident) | An overloaded server sent `404` for files that existed, and the CDN kept those answers |
| 007 | [Starbucks gift cards, 2015](https://sakurity.com/blog/2015/05/21/starbucks.html) | Two transfers at once spent the same balance. This is an outside researcher's account |

Most of the wrong answers are invented too. Don't present them as what real teams believed.

## Writing a new scenario

- Give each question one right answer and explain every choice, right or wrong.
- A false lead must be believable, and the evidence shown must rule it out.
- Don't let the right answer stand out. Vary its position, and don't make it the longest choice every time.
- Put a scenario among others of the same difficulty. `RealContentTest` fails when a harder one comes before an easier one.
- `AcceptanceTest` plays every scenario from its file, so it needs no change.
