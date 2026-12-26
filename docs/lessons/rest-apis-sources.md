# REST APIs module: source log

Every source that a lesson cites, with what it supports. The lessons link to the exact section next to each claim.

**All sources were opened and read on 2026-12-26.** The status of each RFC was checked with the RFC Editor, and the
status of each draft with the IETF Datatracker, on the same day.

- **Standard:** published by the IETF. A lesson may say "must" or "should" because of it.
- **Registry:** an official list kept by IANA.
- **Origin:** the text that defined REST. Not a standard.
- **Draft:** unfinished work that can change or disappear.
- **Convention:** a company, project or author describing their own practice or advice.

## Lesson 1: Resource-oriented design

| Source | Kind | Supports |
|---|---|---|
| [RFC 9110, HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110.html) | Standard (Internet Standard) | What a resource and a representation are; meaning of each method; `201` and `Location`; `PUT` or `POST` to create; safe methods; case-sensitive paths; sensitive data in URIs; `Accept`, `q` and `Vary` |
| [RFC 3986, URI Generic Syntax](https://www.rfc-editor.org/rfc/rfc3986.html) | Standard (Internet Standard) | What the path and the query are for |
| [RFC 5789, PATCH](https://www.rfc-editor.org/rfc/rfc5789.html) | Standard (Proposed Standard) | `PATCH` needs a format that describes changes |
| [RFC 7396, JSON Merge Patch](https://www.rfc-editor.org/rfc/rfc7396.html) | Standard (Proposed Standard) | An example of such a format |
| [RFC 8288, Web Linking](https://www.rfc-editor.org/rfc/rfc8288.html) | Standard (Proposed Standard) | The `Link` header |
| [RFC 10008, QUERY](https://www.rfc-editor.org/rfc/rfc10008.html) | Standard (Proposed Standard, June 2026) | Why `QUERY` exists and what it is for |
| [IANA Link Relations](https://www.iana.org/assignments/link-relations/link-relations.xhtml) | Registry | `next` is a registered name |
| [Fielding's dissertation, chapter 5](https://roy.gbiv.com/pubs/dissertation/rest_arch_style.htm) | Origin | A resource is a concept with a changing value |
| [Fielding, REST APIs must be hypertext-driven](https://roy.gbiv.com/untangled/2008/rest-apis-must-be-hypertext-driven) | Origin | An API without hypermedia should not be called REST |
| [Fowler, Richardson Maturity Model](https://martinfowler.com/articles/richardsonMaturityModel.html) | Convention | The four levels, and that they do not define REST |
| Google [AIP-121](https://google.aip.dev/121), [122](https://google.aip.dev/122), [136](https://google.aip.dev/136), [158](https://google.aip.dev/158), [216](https://google.aip.dev/216) | Convention | Not mirroring the database; plural camelCase names; `:verb` actions; opaque page tokens, and paging from the start; no direct changes of state |
| [Azure REST API Guidelines](https://github.com/microsoft/api-guidelines/blob/vNext/azure/Guidelines.md) | Convention | URL pattern and casing; `:action`; opaque ids; items skipped or repeated across pages |
| [Microsoft, Web API design](https://learn.microsoft.com/en-us/azure/architecture/best-practices/api-design) | Convention | Nesting no deeper than collection, item, collection |
| [Microsoft, Chatty I/O](https://learn.microsoft.com/en-us/azure/architecture/antipatterns/chatty-io/) | Convention | Many small resources cause many requests |
| [Zalando RESTful API Guidelines](https://opensource.zalando.com/restful-api-guidelines/) | Convention | Plural, kebab-case, verb-free names; nesting limits; ids that reveal data; avoiding actions; `sort`; cursors; hypermedia not recommended |
| Stripe API: [Refunds](https://docs.stripe.com/api/refunds/create), [Cancel a PaymentIntent](https://docs.stripe.com/api/payment_intents/cancel) | Convention | A refund as a resource; `/cancel` as a last segment; plural snake_case paths |
| [Winand, No offset](https://use-the-index-luke.com/no-offset) | Convention | Why offset paging gets slow |

## Lesson 2: HTTP status codes

| Source | Kind | Supports |
|---|---|---|
| [RFC 9110, HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110.html) | Standard (Internet Standard) | The classes; unknown codes; the meaning of every code except those below; `Allow`, `Location`, `Retry-After` and `WWW-Authenticate`; explaining errors |
| [RFC 9110 errata](https://www.rfc-editor.org/errata/rfc9110) | Standard (verified erratum 7109) | `308` must not change the method |
| [RFC 6585, Additional Status Codes](https://www.rfc-editor.org/rfc/rfc6585.html) | Standard (Proposed Standard) | `428` and `429` |
| [RFC 8297, Early Hints](https://www.rfc-editor.org/rfc/rfc8297.html) | Standard (Proposed Standard; first published as Experimental) | `103` |
| [RFC 9457, Problem Details](https://www.rfc-editor.org/rfc/rfc9457.html) | Standard (Proposed Standard) | The error format and the rules for each member |
| [IANA Status Code Registry](https://www.iana.org/assignments/http-status-codes/http-status-codes.xhtml) | Registry | Every code and its official name |
| [Google error codes](https://github.com/googleapis/googleapis/blob/master/google/rpc/code.proto) | Convention | `400` for invalid fields |
| [Google AIP-211](https://google.aip.dev/211) | Convention | `403` instead of `404`, and why |
| [Azure REST API Guidelines](https://github.com/microsoft/api-guidelines/blob/vNext/azure/Guidelines.md) | Convention | `400` when validation fails |
| [Azure, Considerations for Service Design](https://github.com/microsoft/api-guidelines/blob/vNext/azure/ConsiderationsForServiceDesign.md) | Convention | `409` for state problems |
| [Microsoft, Asynchronous Request-Reply](https://learn.microsoft.com/en-us/azure/architecture/patterns/asynchronous-request-reply) | Convention | `202` with a place to check the status |
| [Stripe errors](https://docs.stripe.com/api/errors) | Convention | `400` for bad parameters; `402` for valid requests that fail |
| [GitHub, Troubleshooting the REST API](https://docs.github.com/en/rest/using-the-rest-api/troubleshooting-the-rest-api) | Convention | `404` for private repositories; `422` for validation |
| [Zalando RESTful API Guidelines](https://opensource.zalando.com/restful-api-guidelines/) | Convention | `400` also for business rules; advice against `422` |
| [PayPal API responses](https://developer.paypal.com/api/rest/responses/) | Convention | `422` for business rules |
| [Adyen refusal reasons](https://docs.adyen.com/development-resources/refusal-reasons) | Convention | `200` for refused payments |
| [OWASP REST Security](https://cheatsheetseries.owasp.org/cheatsheets/REST_Security_Cheat_Sheet.html) | Convention | No technical details in errors |
| MDN: [301](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/301), [402](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/402) | Convention | Browsers change `POST` to `GET`; `402` has no standard use |

## Lesson 3: Statelessness

| Source | Kind | Supports |
|---|---|---|
| [Fielding's dissertation, chapter 5](https://roy.gbiv.com/pubs/dissertation/rest_arch_style.htm) and [chapter 6](https://roy.gbiv.com/pubs/dissertation/evaluation.htm) | Origin | The constraint, its gains and costs; cookies conflict with REST |
| [RFC 9110, HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110.html) | Standard (Internet Standard) | Each message can be understood on its own |
| [RFC 9111, HTTP Caching](https://www.rfc-editor.org/rfc/rfc9111.html) | Standard (Internet Standard) | Shared caches and `Authorization` |
| [RFC 6265, Cookies](https://www.rfc-editor.org/rfc/rfc6265.html) | Standard (Proposed Standard) | What cookies are for; session ids; automatic sending and CSRF |
| [RFC 6750, Bearer Tokens](https://www.rfc-editor.org/rfc/rfc6750.html) | Standard (Proposed Standard) | Whoever holds a token can use it; TLS; one hour or less; `401` and `403` |
| [RFC 7009, Token Revocation](https://www.rfc-editor.org/rfc/rfc7009.html) | Standard (Proposed Standard) | Revoking self-contained tokens costs state or communication |
| [RFC 7519, JSON Web Token](https://www.rfc-editor.org/rfc/rfc7519.html) | Standard (Proposed Standard) | The fields are optional; `exp` |
| [RFC 7662, Token Introspection](https://www.rfc-editor.org/rfc/rfc7662.html) | Standard (Proposed Standard) | Asking the login server; cached answers |
| [RFC 8725, JWT Best Current Practices](https://www.rfc-editor.org/rfc/rfc8725.html) | Standard (Best Current Practice) | Checking the algorithm, issuer and audience |
| [RFC 9700, OAuth 2.0 Security](https://www.rfc-editor.org/rfc/rfc9700.html) | Standard (Best Current Practice) | No tokens in URIs; refresh token rotation |
| [draft-ietf-httpbis-rfc6265bis](https://datatracker.ietf.org/doc/draft-ietf-httpbis-rfc6265bis/), [draft-ietf-oauth-rfc8725bis](https://datatracker.ietf.org/doc/draft-ietf-oauth-rfc8725bis/) | Draft | Only that replacements for RFC 6265 and RFC 8725 are close to publication |
| [Twelve-Factor App, Processes](https://12factor.net/processes) | Convention | Stateless processes; sessions in a shared store; restarts wipe memory |
| OWASP: [Session Management](https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html), [JSON Web Token](https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_Cheat_Sheet.html), [REST Security](https://cheatsheetseries.owasp.org/cheatsheets/REST_Security_Cheat_Sheet.html) | Convention | Token storage; logging out on the server; server sessions for traditional apps; JWTs are readable; not trusting state from the client |
| [AWS load balancer stickiness](https://docs.aws.amazon.com/elasticloadbalancing/latest/application/edit-target-group-attributes.html) | Convention | A customer moves when their server fails |
| [Microsoft, Design to scale out](https://learn.microsoft.com/en-us/azure/architecture/guide/design-principles/scale-out) | Convention | More servers do not help a slow database |
| Token lifetimes: [Okta](https://developer.okta.com/docs/api/openapi/okta-oauth/guides/overview/), [Microsoft Entra](https://learn.microsoft.com/en-us/entra/identity-platform/configurable-token-lifetimes), [Auth0](https://auth0.com/docs/secure/tokens/access-tokens) | Convention | Default lifetimes |

## Lesson 4: Idempotency

| Source | Kind | Supports |
|---|---|---|
| [RFC 9110, HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110.html) | Standard (Internet Standard) | Safe and idempotent methods; automatic retries; `Retry-After`; `ETag`, `If-Match`, `If-None-Match`; lost updates |
| [RFC 5789, PATCH](https://www.rfc-editor.org/rfc/rfc5789.html) | Standard (Proposed Standard) | `PATCH` is neither safe nor idempotent |
| [RFC 6585, Additional Status Codes](https://www.rfc-editor.org/rfc/rfc6585.html) | Standard (Proposed Standard) | `428` |
| [RFC 6902, JSON Patch](https://www.rfc-editor.org/rfc/rfc6902.html) and [RFC 7396, JSON Merge Patch](https://www.rfc-editor.org/rfc/rfc7396.html) | Standard (Proposed Standards) | The two `PATCH` examples |
| [RFC 10008, QUERY](https://www.rfc-editor.org/rfc/rfc10008.html) | Standard (Proposed Standard, June 2026) | `QUERY` is new |
| [IANA Method Registry](https://www.iana.org/assignments/http-methods) | Registry | Which methods are safe and idempotent |
| [Idempotency-Key header, draft 09](https://datatracker.ietf.org/doc/html/draft-ietf-httpapi-idempotency-key-header-09) | Draft (2026-11-21) | Header format, reuse, expiry, fingerprints, suggested status codes, risks |
| AWS: [Making retries safe](https://aws.amazon.com/builders-library/making-retries-safe-with-idempotent-APIs/), [Timeouts, retries and backoff](https://aws.amazon.com/builders-library/timeouts-retries-and-backoff-with-jitter/), [Exponential backoff and jitter](https://aws.amazon.com/blogs/architecture/exponential-backoff-and-jitter/) | Convention | Saving the key and the change together; timeouts mean "unknown"; backoff, jitter and the 243 calls |
| [Google AIP-194](https://google.aip.dev/194) and [Cloud Storage retries](https://docs.cloud.google.com/storage/docs/retry-strategy) | Convention | Two different answers to "which errors may be retried?" |
| Stripe: [Idempotent requests](https://docs.stripe.com/api/idempotent_requests), [API v2](https://docs.stripe.com/api-v2-overview), [Error handling](https://docs.stripe.com/error-low-level), [Webhooks](https://docs.stripe.com/webhooks) | Convention | How long keys last; replaying a `500`; duplicate events |
| [Adyen, API idempotency](https://docs.adyen.com/development-resources/api-idempotency/) | Convention | Keys last 7 to 14 days |
| [PayPal, Idempotency](https://developer.paypal.com/api/rest/reference/idempotency/) | Convention | Repeats return the latest status |
| [PostgreSQL, INSERT](https://www.postgresql.org/docs/current/sql-insert.html) | Convention (product documentation) | `ON CONFLICT DO NOTHING RETURNING`. The lesson's SQL was also run on PostgreSQL 18 |
| [PostgreSQL, Transaction isolation](https://www.postgresql.org/docs/current/transaction-iso.html) | Convention (product documentation) | A waiting `UPDATE` checks its condition again. Also run on PostgreSQL 18 |
| [Leach, Implementing Stripe-like idempotency keys](https://brandur.org/idempotency-keys) | Convention (personal article, 2017) | Working in stages when another company is called |

## Recheck these first

| What | Why |
|---|---|
| RFC 6265 and RFC 8725 | Both replacements were in the RFC Editor's queue |
| The Idempotency-Key draft | It can change, and expires on 2027-05-25 |
| `QUERY` | Support in frameworks, proxies and browsers was not researched |
| Company figures, such as token and key lifetimes | They change without notice |
