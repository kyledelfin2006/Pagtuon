# Statelessness

**After this lesson you can:**

- explain what "stateless" means, and what it doesn't
- tell application state from resource state
- compare sessions, opaque tokens and signed tokens
- plan how to end a login before it expires

**Before you start:** know resources (lesson 1) and `401` and `403` (lesson 2).

## The essentials

An app runs on one server. It gets busy, so the team adds a second one. The next day, customers complain that they are logged out at random.

```text
server 1   POST /login     creates session abc and keeps it in memory
server 1   GET  /balance   200   knows session abc
server 2   GET  /balance   401   has never heard of session abc
```

A **load balancer** spreads requests over the servers. Whether a request works now depends on which server gets it. It seems random, but it isn't.

The cause is that a server **remembered** something about the customer that the next request needed. A **stateless** API avoids this: every request carries all that is needed to understand it, and no server relies on its own memory of earlier requests.

Stateless doesn't mean "no data". Balances and payments still live in a database. The question is **where** something is kept:

- In the memory of one server: other servers can't see it, and a restart deletes it.
- In a store that all servers share: any server can answer.
- In the request itself: any server can answer.

For logins, there are two common fixes:

1. Keep sessions in a **shared store**. Deleting a session there ends the login at once.
2. Give the customer a **signed token** that any server can check by itself. But it stays valid until it expires, even after logging out, unless you add something to stop it.

Sending each customer to the same server every time only hides the problem. When that server restarts, its customers are still logged out.

The same idea works beyond logins. If a form has several screens, let the app keep the answers and send them together at the end.

That is enough for the quick check. The rest of the lesson looks at the rule itself, tokens and the difficult part: logging someone out.

## The rule and where it comes from

Statelessness is one of the constraints that define REST. Roy Fielding wrote that a request can't use [any context stored on the server][fielding-stateless], and that session state stays with the client.

He also listed [what you gain and what you pay][fielding-stateless]:

| Gain | Why |
|---|---|
| Visibility | One request is enough to understand what is going on |
| Reliability | It is easier to recover when something fails halfway |
| Scalability | Servers don't hold anything between requests |

| Cost | Why |
|---|---|
| More data | The same details are sent again and again |
| Less control | The server depends on every version of the client doing it right |

HTTP itself is also called stateless. The standard says that each message can be [understood on its own][9110-stateless], which is what allows load balancing. But that is about messages. You can still build a stateful application on top of HTTP, and cookies were [made for exactly that][6265].

## Two kinds of state

| Question | Application state | Resource state |
|---|---|---|
| **What** | Where this client is in its work | The data itself |
| **Example** | "Is on page 3", "filled in the first screen" | The balance, a payment, a saved draft |
| **Belongs** | With the client | On the server |

Paging shows the difference. Here the server must remember where each client is:

```http
GET /payments/next HTTP/1.1
Host: api.example.com
```

Here the request says it:

```http
GET /payments?after=81&limit=20 HTTP/1.1
Host: api.example.com
```

What if the server really must keep unfinished work, for example so that a customer can continue on another phone? Then make it a resource with its own URI, such as `/transfer-drafts/42`. It is now ordinary data that any server can load, and no longer a hidden memory.

**A warning:** the client may hold state, but you can't trust it. If a request says `"isAdmin": true` or `"price": 1`, check it. OWASP lists [passing such state from the client][owasp-rest] to the server as a mistake, because it can be changed or replayed.

## Who is this? Sessions and tokens

Because every request stands alone, every request must show who sent it. The real question is where the facts behind that proof are kept.

### Session id

The server stores the session and gives the client a random id, usually in a cookie:

```http
HTTP/1.1 204 No Content
Set-Cookie: SID=k7Qz4vX9; Path=/; Secure; HttpOnly; SameSite=Lax
```

```http
GET /balance HTTP/1.1
Host: api.example.com
Cookie: SID=k7Qz4vX9
```

The id means nothing by itself. The server [looks up the rest][6265-session].

### Opaque token

The same idea, usually sent in a header. The API looks the token up, or asks the login server about it, which is called [introspection][7662].

```http
GET /balance HTTP/1.1
Host: api.example.com
Authorization: Bearer 8xLOxBtZp8
```

### Signed token

A **JWT** (JSON Web Token) carries the facts itself:

```json
{
  "iss": "https://login.example.com",
  "aud": "https://api.example.com",
  "sub": "customer-7",
  "exp": 1798300800,
  "jti": "b1f7c2"
}
```

It has a signature, so any server with the right key can check it without a lookup.

| Proof | Lookup for each request | End it at once |
|---|---|---|
| Session id | Yes | Yes, delete the session |
| Opaque token | Yes | Yes, unless the answer is cached |
| Signed token | No | No |
| Signed token and a list of ended ones | Yes, the list | Yes |

### Which of these is stateless?

This is where people argue, because two meanings are in use:

- **In Fielding's sense**, a session in a shared store is still state about the client on the server. It isn't strictly REST.
- **In daily operations**, "stateless" means that the server *process* keeps nothing. [Twelve-Factor][12factor] asks for this and suggests a shared store for sessions.

The shared store solves the problem from the start of this lesson, even though it breaks the strict rule. Fielding himself wrote that [cookies conflict with REST][fielding-cookies]. Most teams use them anyway, and for good reasons.

## Using bearer tokens safely

A **bearer token** works for [whoever holds it][6750-bearer], like cash. If someone copies it, they are the customer.

- **Send it only over an encrypted connection.** The standard [requires TLS or an equivalent][6750-threats].
- **Put it in the `Authorization` header.** Never put it in the URI, where it ends up in logs and in the browser history. The current security guidance [forbids it][9700-query].
- **Answer `401` when it is missing or no longer valid**, and `403` when it is valid but [doesn't allow this][6750-errors]:

```http
HTTP/1.1 401 Unauthorized
WWW-Authenticate: Bearer realm="payments", error="invalid_token", error_description="The token expired"
```

For JWTs, check all of this on **every** request:

1. The signature, with an algorithm that **you** chose. Don't trust the token's own `alg` value: some libraries [accepted tokens][8725-alg] that an attacker had changed to `none`.
2. The issuer (`iss`), and that the [key belongs to it][8725-iss].
3. The audience (`aud`). If one login server serves several APIs, a token for another API [must be refused][8725-aud].
4. The time. After `exp`, the token [must not be accepted][7519-exp].

The JWT standard makes [all of these fields optional][7519-claims]. You must decide which ones you require.

**A signed token isn't secret.** Anyone who has it [can read it][owasp-jwt-readable]. Don't put private details in it.

### Where should a browser keep it?

| Place | Risk |
|---|---|
| `localStorage` | Any script on the page can read it. OWASP says [never to put tokens there][owasp-storage] |
| `HttpOnly` cookie | Scripts can't read it, but browsers [send it automatically][6265-csrf] |

Automatic sending makes **CSRF** possible: another website makes the browser send a request with the customer's cookie. So cookies need protection against it, whether they hold a session id or a JWT. The cause is the automatic sending, not the session.

## Ending a login early

A customer reports a stolen phone. With a shared session, you delete it, and the next request fails. With a signed token, no server asks anyone, so nothing stops it.

People often say that JWTs can't be revoked. That is too strong. They can, but every way [brings back some state or communication][7009-notes]:

| Method | How | Price |
|---|---|---|
| Short life | The token expires soon | A stolen token works until then |
| Refresh token | A second token gets new short ones, and can be cancelled | The login server keeps state |
| Deny list | Store the ids (`jti`) of ended tokens | A lookup for each request |
| Introspection | Ask the login server | A network call. A cached answer [can be out of date][7662-cache] |
| Changing the key | All tokens signed with it stop working | Everyone is logged out |

The bearer token standard recommends a life of [one hour or less][6750-threats]. Real defaults vary: [Okta][okta-life] uses 60 minutes for its own login server, [Microsoft Entra][entra-life] a random 60 to 90 minutes, and [Auth0][auth0-life] 24 hours for a custom API. Choose the number yourself. It is how long a stolen token keeps working.

Refresh tokens are often **rotated**: each one works once and is replaced. If an old one appears again, either the customer or a thief is using a copy. The server [can't tell which][9700-rotation], so it ends the login for both.

## Scaling, failures and caching

When any server can answer any request:

- You can add or remove servers at any time.
- A crash loses the requests in progress, but no logins.
- You can deploy without logging anyone out. In-memory sessions disappear at every restart, [even with one server][12factor].

Two warnings:

- **The load doesn't disappear.** It often moves to the database or session store. If that is the slow part, [more servers won't help][azure-scale]. If the store is down, nobody is logged in.
- **"Sticky sessions" aren't a fix.** The load balancer can keep a customer on one server, but it must [pick another when that one fails][aws-sticky]. They can be useful while you move to a better design.

### Caching

A complete request is easier to cache, but personal answers need care. A shared cache [must not reuse][9111-auth] an answer to a request with `Authorization`, unless the answer allows it. That protection doesn't cover cookies, so say it yourself:

```http
HTTP/1.1 200 OK
Content-Type: application/json
Cache-Control: private, no-store

{ "balance": 320, "currency": "PHP" }
```

## Which one should you choose?

| Situation | Often a good fit |
|---|---|
| A website with its own backend | Session id in a cookie, with a shared store |
| Many services that check logins | Short signed tokens and refresh tokens |
| Logging out must work at once | Shared sessions, or a deny list |
| Other companies use your API | Tokens in the `Authorization` header |

For traditional web applications, OWASP [prefers server-side sessions][owasp-prefer]. Pagtuon uses them too, and it runs on one server that keeps them in its own memory. That is simple, and it has a price: a restart logs everyone out, and a second server would bring exactly the bug from this lesson. A shared store would have to come first.

"Tokens scale, sessions don't" is too simple. A lookup in a shared store is one more step, and many systems can afford it. Measure before you decide.

## Common mistakes

- Keeping anything a later request needs in the memory of one server: sessions, uploads, counters, unfinished forms.
- Believing that stateless means "no database".
- Choosing JWTs because they are modern, then adding a lookup for each request.
- Deleting the cookie at logout, but not the session. A copy of the id [still works][owasp-logout].
- Tokens in URIs.
- Different signing keys on each server. It looks exactly like the bug in this lesson.

**How to find this bug:** run one server only. If the problem goes away, look for something that lives in one server's memory.

## Summary

- Every request carries what is needed to understand it. No server depends on its own memory.
- Data belongs on the server. The client's place in its work belongs with the client.
- A shared store and a signed token both fix random logouts.
- Sessions are easy to end. Signed tokens are easy to check. You pay for one with the other.
- Check a token fully, on every request.

## Exercises

1. Which of these are application state, and which are resource state? The search filter a customer is using; the customer's address; the step they have reached in a form; a payment.
2. An API counts failed logins in the memory of each server and blocks an account after five. There are four servers. What can go wrong?
3. A teammate says: "We use JWTs, so logging out is instant. The app deletes the token." What is missing?
4. Sessions are in a shared store. Is the API stateless?
5. Your API accepts tokens from a login server that is shared with a game. A player's token works in the payments API. Which check is missing?

### Answers

1. **Application, resource, application, resource.** If the form must continue on another device, save it as a draft. Then it becomes a resource.
2. **An attacker gets up to 20 tries instead of 5**, because each server counts on its own. A restart also sets the counter back to zero. Keep it in a shared store.
3. **Only one copy was deleted.** A stolen copy works until it expires. Use a short life, and a deny list if it must stop at once.
4. **It depends on the meaning.** The server processes keep nothing, so you can add and restart them freely. In Fielding's strict sense, the session is still client context on the server.
5. **The audience (`aud`).** The payments API must refuse tokens that weren't made for it.

## References

All sources were opened on 26 December 2026.

**Standards and official guidance**

- [RFC 9110: HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110.html) and [RFC 9111: HTTP Caching](https://www.rfc-editor.org/rfc/rfc9111.html), Internet Standards
- [RFC 6265: HTTP State Management Mechanism](https://www.rfc-editor.org/rfc/rfc6265.html), Proposed Standard. A replacement is [close to publication][6265bis]
- [RFC 6750: Bearer Token Usage](https://www.rfc-editor.org/rfc/rfc6750.html), Proposed Standard
- [RFC 7009: Token Revocation](https://www.rfc-editor.org/rfc/rfc7009.html) and [RFC 7662: Token Introspection](https://www.rfc-editor.org/rfc/rfc7662.html), Proposed Standards
- [RFC 7519: JSON Web Token](https://www.rfc-editor.org/rfc/rfc7519.html), Proposed Standard
- [RFC 8725: JWT Best Current Practices](https://www.rfc-editor.org/rfc/rfc8725.html), Best Current Practice. A replacement is [close to publication][8725bis]
- [RFC 9700: OAuth 2.0 Security](https://www.rfc-editor.org/rfc/rfc9700.html), Best Current Practice

**Where REST comes from**

- Roy Fielding: Architectural Styles and the Design of Network-based Software Architectures, [chapter 5](https://roy.gbiv.com/pubs/dissertation/rest_arch_style.htm) and [chapter 6](https://roy.gbiv.com/pubs/dissertation/evaluation.htm)

**Guides and product documentation, which are conventions**

- [The Twelve-Factor App: Processes][12factor]
- OWASP cheat sheets: [Session Management](https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html), [JSON Web Token](https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_Cheat_Sheet.html), [REST Security](https://cheatsheetseries.owasp.org/cheatsheets/REST_Security_Cheat_Sheet.html)
- [AWS: Sticky sessions][aws-sticky]
- [Microsoft: Design to scale out][azure-scale]
- Token lifetimes: [Okta][okta-life], [Microsoft Entra][entra-life], [Auth0][auth0-life]

[fielding-stateless]: https://roy.gbiv.com/pubs/dissertation/rest_arch_style.htm#sec_5_1_3
[fielding-cookies]: https://roy.gbiv.com/pubs/dissertation/evaluation.htm#sec_6_3_4_2
[9110-stateless]: https://www.rfc-editor.org/rfc/rfc9110.html#section-3.3
[9111-auth]: https://www.rfc-editor.org/rfc/rfc9111.html#section-3.5
[6265]: https://www.rfc-editor.org/rfc/rfc6265.html#section-1
[6265-session]: https://www.rfc-editor.org/rfc/rfc6265.html#section-8.4
[6265-csrf]: https://www.rfc-editor.org/rfc/rfc6265.html#section-8.2
[6265bis]: https://datatracker.ietf.org/doc/draft-ietf-httpbis-rfc6265bis/
[6750-bearer]: https://www.rfc-editor.org/rfc/rfc6750.html#section-1.2
[6750-errors]: https://www.rfc-editor.org/rfc/rfc6750.html#section-3.1
[6750-threats]: https://www.rfc-editor.org/rfc/rfc6750.html#section-5.3
[7009-notes]: https://www.rfc-editor.org/rfc/rfc7009.html#section-3
[7519-claims]: https://www.rfc-editor.org/rfc/rfc7519.html#section-4.1
[7519-exp]: https://www.rfc-editor.org/rfc/rfc7519.html#section-4.1.4
[7662]: https://www.rfc-editor.org/rfc/rfc7662.html#section-2
[7662-cache]: https://www.rfc-editor.org/rfc/rfc7662.html#section-4
[8725-alg]: https://www.rfc-editor.org/rfc/rfc8725.html#section-2.1
[8725-iss]: https://www.rfc-editor.org/rfc/rfc8725.html#section-3.8
[8725-aud]: https://www.rfc-editor.org/rfc/rfc8725.html#section-3.9
[8725bis]: https://datatracker.ietf.org/doc/draft-ietf-oauth-rfc8725bis/
[9700-query]: https://www.rfc-editor.org/rfc/rfc9700.html#section-4.3.2
[9700-rotation]: https://www.rfc-editor.org/rfc/rfc9700.html#section-4.14.2
[12factor]: https://12factor.net/processes
[owasp-rest]: https://cheatsheetseries.owasp.org/cheatsheets/REST_Security_Cheat_Sheet.html
[owasp-storage]: https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html#the-localstorage-api
[owasp-logout]: https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html#expire-and-max-age-attributes
[owasp-prefer]: https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_Cheat_Sheet.html#not-using-jwts
[owasp-jwt-readable]: https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_Cheat_Sheet.html#signed-jwts-are-not-confidential
[aws-sticky]: https://docs.aws.amazon.com/elasticloadbalancing/latest/application/edit-target-group-attributes.html#duration-based-stickiness
[azure-scale]: https://learn.microsoft.com/en-us/azure/architecture/guide/design-principles/scale-out#recommendations
[okta-life]: https://developer.okta.com/docs/api/openapi/okta-oauth/guides/overview/#token-lifetime
[entra-life]: https://learn.microsoft.com/en-us/entra/identity-platform/configurable-token-lifetimes#access-tokens
[auth0-life]: https://auth0.com/docs/secure/tokens/access-tokens#custom-api-token-lifetime
