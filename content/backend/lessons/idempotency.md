# Idempotency

**After this lesson you can:**

- tell a safe method from an idempotent one
- predict what a retry does for each HTTP method
- design a payment endpoint that never charges twice
- stop two people from overwriting each other's changes

**Before you start:** know how methods map to resources (lesson 1) and what the common status codes mean (lesson 2).

## The essentials

A customer taps Pay once. The app sends the request, waits 30 seconds and gives up. Did the payment go through?

The app can't know. Three different things look exactly the same from the outside:

1. The request never reached the server.
2. The server failed halfway.
3. The payment worked, and only the reply was lost.

So a timeout means "unknown", not "failed". AWS warns that [a timeout doesn't mean nothing happened][aws-retries]. If the app gives up, the payment may be missing. If it tries again, the customer may pay twice.

The way out is to make trying again harmless. An operation is **idempotent** when doing it many times is meant to have the same effect on the server as doing it once.

- "Set the address to 12 Mabini Street" is idempotent. Say it five times and the address is the same.
- "Take 500 pesos" is not. Say it five times and 2,500 pesos are gone.

Creating a payment with `POST` is like the second one. The usual fix is an **idempotency key**: a unique value that the app creates once for each payment and sends again with every retry.

```http
POST /payments HTTP/1.1
Host: api.example.com
Content-Type: application/json
Idempotency-Key: "8e03978e-40d5-43e8-bc93-6894a57f9324"

{ "receiver": "acc_72", "amount": 500, "currency": "PHP" }
```

The server then follows four steps:

1. Save the key in the database, which accepts each key only once.
2. If the key was already there, don't charge. Answer from the first request.
3. Otherwise, charge the customer.
4. Save the result next to the key.

If the same key arrives with a different amount, something is wrong in the app. Refuse it instead of guessing.

That is enough for the quick check. The rest of the lesson explains why this works and where it breaks.

## Safe and idempotent

The HTTP standard defines two properties of methods. They are easy to mix up.

- **Safe:** the client asks only to read. It [does not request or expect any change][9110-safe].
- **Idempotent:** the [intended effect of many identical requests is the same as for one][9110-idem].

Every safe method is also idempotent, because reading twice changes nothing. The reverse isn't true: `DELETE` changes something, but deleting twice leaves the same result as deleting once.

| Method | Safe | Idempotent |
|---|---|---|
| `GET`, `HEAD`, `OPTIONS` | Yes | Yes |
| `QUERY` | Yes | Yes |
| `PUT`, `DELETE` | No | Yes |
| `POST` | No | No |
| `PATCH` | No | No |

The values come from the [IANA method registry][iana-methods]. `QUERY`, a read that can carry a body, is new: [RFC 10008][10008] was published in June 2026.

### The word that matters is "intended"

Both definitions describe what the client asks for, not everything the server does. A server may [log each request separately][9110-idem] or keep a history, and the method is still idempotent.

The **response may also differ**. Suppose the reply to a `DELETE` gets lost, and the app sends it again:

```http
DELETE /payment-links/42 HTTP/1.1
Host: api.example.com
```

The first attempt was answered with `204 No Content`. The second gets this:

```http
HTTP/1.1 404 Not Found
```

The link is gone after one request and gone after two, so this is still idempotent. The standard doesn't discuss this exact case. It follows from the definition, which allows a different response.

### The method is a promise your code must keep

HTTP doesn't make your `PUT` idempotent. If the handler sends an email on every call, a retry sends two emails. The method only tells clients what they may assume.

### Why PATCH is not on the list

`PATCH` sends instructions for a change, and some instructions add up. RFC 5789 says the method is [neither safe nor idempotent][5789], but that a single request can be written to be idempotent.

This one sets a value, so repeating it is harmless:

```http
PATCH /payment-links/42 HTTP/1.1
Host: api.example.com
Content-Type: application/merge-patch+json

{ "status": "disabled" }
```

This one [appends to a list][6902-add], so every repeat adds another note:

```http
PATCH /payment-links/42 HTTP/1.1
Host: api.example.com
Content-Type: application/json-patch+json

[{ "op": "add", "path": "/notes/-", "value": "Called the customer" }]
```

A proxy or a general HTTP library sees only the word `PATCH`, so it has to assume the worst.

## Who may retry

RFC 9110 gives [different rules to clients and proxies][9110-idem]:

- A client **should not** automatically retry a non-idempotent method, unless it knows that the request is really idempotent or that the first one was never applied.
- A proxy **must not** automatically retry a non-idempotent request.
- A client **should not** automatically retry an automatic retry that failed.

The status code helps, but it doesn't replace these rules.

| Result | What it tells you about the first attempt |
|---|---|
| Timeout or lost connection | Nothing. It may have worked |
| `502` or `504` | A server in between got a bad reply or none. The work may be done |
| `500` | The server failed, perhaps after doing part of the work |
| `503` | The server can't handle it now. It may send [`Retry-After`][9110-retry-after] |
| `429` | Too many requests. Slow down, then try again |

`Retry-After` tells the client [how long to wait][9110-retry-after]. It doesn't say that repeating is harmless.

Which errors to retry is a matter of convention, and guides disagree. Google's API guideline retries [only one error code, `UNAVAILABLE`][aip-194], automatically. Google Cloud Storage retries [408, 429 and every 5xx][gcs-retry], provided that the operation is idempotent.

### Retry politely

When a service struggles, thousands of clients retrying at once can keep it down. Engineering guides, not standards, suggest four habits:

- **Back off:** wait longer after each failure, up to a [maximum][aws-retries].
- **Add jitter:** make the wait random, so clients [don't all return at the same moment][aws-jitter].
- **Stop:** limit the number of attempts.
- **Retry in one layer only:** if five layers each try three times, one tap can become [243 calls][aws-retries] to the last layer.

## Idempotency keys in detail

The `Idempotency-Key` header is **not a standard yet**. It is described in an [IETF draft][key-draft], version 09 from 21 November 2026, which can still change. Payment companies have used the idea for years, each with its own rules. So always read the documentation of the API you call.

### What the draft says

- The value is a [string in double quotes][key-syntax]. Many existing APIs, such as Stripe, show it without quotes.
- A key [must not be reused with a different payload][key-unique]. A random UUID is recommended.
- The server should [publish how long it keeps keys][key-expiry].

It also suggests [status codes for the problem cases][key-errors]:

| Situation | Suggested code |
|---|---|
| The key is required but missing | `400` |
| Same key, different payload | `422` |
| Same key, and the first request is still running | `409` |

Here is a retry that arrives too early:

```http
HTTP/1.1 409 Conflict
Content-Type: application/problem+json

{
  "type": "https://api.example.com/problems/request-in-progress",
  "title": "This payment is still being processed",
  "status": 409
}
```

The app should wait and send the same key again. A new key would start a second payment.

### Storing keys

Checking for the key first and saving it afterwards is not enough. Two copies of a request can arrive together, both find nothing, and both charge. The check and the save must be **one step** that only one request can win. A unique constraint in the database does this:

```sql
CREATE TABLE idempotency_keys (
  client_id     text NOT NULL,
  key           text NOT NULL,
  request_hash  text NOT NULL,
  response      jsonb,
  created_at    timestamptz NOT NULL DEFAULT now(),
  PRIMARY KEY (client_id, key)
);

INSERT INTO idempotency_keys (client_id, key, request_hash)
VALUES ('customer-7', '8e03978e', 'hash-of-the-body')
ON CONFLICT (client_id, key) DO NOTHING
RETURNING key;
```

If a row comes back, this request owns the key and may continue. If [no row comes back][pg-insert], another request was first.

Four details matter:

- **Scope:** store the key together with the client. Otherwise one customer who guesses a key could [receive another customer's response][key-security].
- **Fingerprint:** store a hash of the request, so that you notice the same key with a different amount. The draft makes this [optional][key-fingerprint]. For payments, do it.
- **One transaction:** save the key and the business change [together][aws-idem]. If the server crashes in between, both disappear and the retry starts clean.
- **Expiry:** keep keys longer than any client keeps retrying. Once a key is deleted, a late retry looks new. A second rule in the database, such as one payment per order, still protects you then.

### When another company moves the money

A database transaction can't undo a call to a payment provider. If the server crashes after that call, the money has moved but your database doesn't know. A common design, described in [an article by the engineer Brandur Leach][brandur], is to work in stages:

1. Save the key and a payment marked "pending", and commit.
2. Call the provider, passing a key of your own that you saved in step 1.
3. Save the outcome, and commit.

After a crash, a retry or a background job finds the pending payment and repeats step 2 with the **same** key, so the provider doesn't charge again. In this design, a second request that arrives during step 2 can see that the first is still running. That is when `409` is useful.

### The same idea, different contracts

| API | How long keys last | A repeat returns |
|---|---|---|
| Stripe v1 | [At least 24 hours][stripe-idem] | The saved response, [even a 500][stripe-idem] |
| Stripe v2 | [30 days][stripe-v2] | An updated response. Failed work runs again |
| Adyen | [7 to 14 days][adyen] | The first response |
| PayPal | [Depends on the API][paypal] | The latest status |

Look at the `500` in the first row. While Stripe v1 keeps the key, retrying gives the same error again. The result is still unknown, so Stripe advises [finding out what happened][stripe-500] before you use a new key.

## Conditional requests: retries meet other people

Idempotency protects you from your own repeats. It doesn't protect you from someone else.

Ana and Ben both open the same payment link. Ana changes the amount and saves. Ben still sees the old version, changes the title and saves. His `PUT` replaces everything, so Ana's change is gone. The standard calls this the [lost update problem][9110-conditional].

An **ETag** solves it. It is an [opaque label][9110-etag] for one version of a resource:

```http
HTTP/1.1 200 OK
Content-Type: application/json
ETag: "v3"

{ "title": "Rent", "amount": 500 }
```

Ben sends the label back with `If-Match`, which means "only if it is still this version":

```http
PUT /payment-links/42 HTTP/1.1
Host: api.example.com
Content-Type: application/json
If-Match: "v3"

{ "title": "Rent for May", "amount": 500 }
```

If Ana saved first, the version is no longer `"v3"`. The server [must not make the change][9110-if-match], and normally answers:

```http
HTTP/1.1 412 Precondition Failed
```

Ben's app loads the new version and lets him decide.

| Header | Meaning | If the condition is false |
|---|---|---|
| `If-Match: "v3"` | Change it only if it is still version 3 | The change isn't made, usually `412` |
| `If-None-Match: *` | Create it only if [nothing exists][9110-if-none-match] | `412` |
| `If-None-Match: "v3"` on a `GET` | Send it only if it changed | `304`, without a body |

An API can also insist on a condition by answering [`428 Precondition Required`][6585-428] when it is missing.

**Edge cases:**

- `If-Match` needs a **strong** ETag. One that starts with `W/` is weak and [never matches][9110-if-match].
- A `412` after a retry can come from your own first attempt, which worked and changed the version. Load the resource and compare before you report a conflict.

## Simultaneous requests: when a key isn't enough

Two people share an account with 500 pesos. Both withdraw 500 at the same moment. These are two real withdrawals with two different keys, so a key doesn't stop either of them.

The danger is in checking and saving separately. Both requests read 500, both see enough money, and both pay out. The fix is to check and subtract in one statement:

```sql
UPDATE accounts
SET balance = balance - 500
WHERE id = 7 AND balance >= 500;
```

In PostgreSQL, the second `UPDATE` waits for the first transaction to finish and then [checks the condition again][pg-iso] with the new balance. It finds too little money and changes no row. Your code must look at the number of changed rows: zero means that nothing was subtracted, so nothing may be paid out.

## Trade-offs and limits

- **Not every endpoint needs keys.** If the client can choose the id, `PUT /payments/{id}` is idempotent without extra storage. Keys are for `POST` requests whose repeats would hurt.
- **Keys cost something:** storage, cleaning up, and rules for every edge case above.
- **It isn't "exactly once".** The network may deliver a request many times. Your code makes the *effect* happen once, and only while the key is kept.
- **It works in both directions.** Stripe says its webhooks [may deliver the same event more than once][stripe-webhooks], so the receiver should remember which events it has handled.

## Common mistakes

- Creating a new key for each retry. The server then sees a new payment every time.
- Creating the key from the amount and receiver alone. Two real payments of 500 to the same person would become one.
- Checking for the key and saving it in two separate steps.
- Treating a timeout as a failure and telling the customer to pay again.
- Believing that idempotent means "always the same response".
- Calling `Idempotency-Key` an HTTP standard. It is a draft.

## Summary

- A timeout leaves the result unknown. Make retries harmless instead of guessing.
- Safe means read only. Idempotent means that repeating has the same intended effect.
- `GET`, `HEAD`, `OPTIONS`, `QUERY`, `PUT` and `DELETE` are idempotent. `POST` and `PATCH` are not, unless you make them so.
- An idempotency key labels one intention. Claim it in one step, before any money moves.
- `If-Match` with an ETag protects changes made by other people.
- Keys stop repeats. To stop two different requests from spending the same money, check and change it in one statement.

## Exercises

1. A `PUT` that sets a customer's address writes a line to an audit log on every call. Is it still idempotent?
2. An app gets `504` for `POST /payments`, sent without a key. What should it do?
3. Your key table is cleaned every hour. A phone is offline for three hours, then retries. What happens?
4. `PATCH /accounts/7` has the body `{ "addToBalance": 100 }`. Give two ways to make a retry harmless.
5. Two requests with the same key arrive at the same moment. The server runs a `SELECT`, finds nothing, then runs an `INSERT` without a unique constraint. What goes wrong?

### Answers

1. **Yes.** The client asked for one address, and the result is the same. Logging each request is explicitly allowed.
2. **Find out before paying again.** `504` means that a server in between got no reply in time, so the payment may exist. The app should look it up, for example in the list of recent payments. With a key, it could simply have retried.
3. **The customer may pay twice.** The key is gone, so the retry looks new. Keep keys longer than the longest retry, and add a rule such as one payment per order.
4. **Send an idempotency key, or send `If-Match` with the ETag.** With `If-Match`, the first attempt changes the version, so the repeat is refused. Setting the final balance instead would be idempotent, but it could overwrite another change.
5. **Both charge.** Each one checks before the other has saved. A unique constraint makes the database pick one winner.

## References

All sources were opened on 26 December 2026.

**Standards**

- [RFC 9110: HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110.html), Internet Standard
- [RFC 5789: PATCH Method for HTTP](https://www.rfc-editor.org/rfc/rfc5789.html), Proposed Standard
- [RFC 6585: Additional HTTP Status Codes](https://www.rfc-editor.org/rfc/rfc6585.html), Proposed Standard
- [RFC 6902: JSON Patch](https://www.rfc-editor.org/rfc/rfc6902.html), Proposed Standard
- [RFC 7396: JSON Merge Patch](https://www.rfc-editor.org/rfc/rfc7396.html), Proposed Standard
- [RFC 10008: The HTTP QUERY Method](https://www.rfc-editor.org/rfc/rfc10008.html), Proposed Standard
- [IANA HTTP Method Registry][iana-methods]

**Draft, not a standard**

- [The Idempotency-Key HTTP Header Field, draft 09][key-draft]

**Guides and product documentation**

- AWS Builders' Library: [Making retries safe with idempotent APIs][aws-idem] and [Timeouts, retries, and backoff with jitter][aws-retries]
- AWS Architecture Blog: [Exponential backoff and jitter][aws-jitter]
- Google: [AIP-194, Automatic retry configuration][aip-194] and [Cloud Storage retry strategy][gcs-retry]
- Stripe: [Idempotent requests][stripe-idem], [API v2 overview][stripe-v2], [Advanced error handling][stripe-500] and [Webhooks][stripe-webhooks]
- [Adyen: API idempotency][adyen]
- [PayPal: Idempotency][paypal]
- PostgreSQL: [INSERT][pg-insert] and [Transaction isolation][pg-iso]
- [Brandur Leach: Implementing Stripe-like idempotency keys in Postgres][brandur], a personal article from 2017

[9110-safe]: https://www.rfc-editor.org/rfc/rfc9110.html#section-9.2.1
[9110-idem]: https://www.rfc-editor.org/rfc/rfc9110.html#section-9.2.2
[9110-retry-after]: https://www.rfc-editor.org/rfc/rfc9110.html#section-10.2.3
[9110-conditional]: https://www.rfc-editor.org/rfc/rfc9110.html#section-13
[9110-etag]: https://www.rfc-editor.org/rfc/rfc9110.html#section-8.8.3
[9110-if-match]: https://www.rfc-editor.org/rfc/rfc9110.html#section-13.1.1
[9110-if-none-match]: https://www.rfc-editor.org/rfc/rfc9110.html#section-13.1.2
[5789]: https://www.rfc-editor.org/rfc/rfc5789.html#section-2
[6585-428]: https://www.rfc-editor.org/rfc/rfc6585.html#section-3
[6902-add]: https://www.rfc-editor.org/rfc/rfc6902.html#section-4.1
[10008]: https://www.rfc-editor.org/rfc/rfc10008.html#section-2
[iana-methods]: https://www.iana.org/assignments/http-methods
[key-draft]: https://datatracker.ietf.org/doc/html/draft-ietf-httpapi-idempotency-key-header-09
[key-syntax]: https://datatracker.ietf.org/doc/html/draft-ietf-httpapi-idempotency-key-header-09#section-2.1
[key-unique]: https://datatracker.ietf.org/doc/html/draft-ietf-httpapi-idempotency-key-header-09#section-2.2
[key-expiry]: https://datatracker.ietf.org/doc/html/draft-ietf-httpapi-idempotency-key-header-09#section-2.3
[key-fingerprint]: https://datatracker.ietf.org/doc/html/draft-ietf-httpapi-idempotency-key-header-09#section-2.4
[key-errors]: https://datatracker.ietf.org/doc/html/draft-ietf-httpapi-idempotency-key-header-09#section-2.7
[key-security]: https://datatracker.ietf.org/doc/html/draft-ietf-httpapi-idempotency-key-header-09#section-5
[aws-retries]: https://aws.amazon.com/builders-library/timeouts-retries-and-backoff-with-jitter/
[aws-idem]: https://aws.amazon.com/builders-library/making-retries-safe-with-idempotent-APIs/
[aws-jitter]: https://aws.amazon.com/blogs/architecture/exponential-backoff-and-jitter/
[aip-194]: https://google.aip.dev/194#retryable-codes
[gcs-retry]: https://docs.cloud.google.com/storage/docs/retry-strategy#retryable
[stripe-idem]: https://docs.stripe.com/api/idempotent_requests
[stripe-v2]: https://docs.stripe.com/api-v2-overview#idempotency-differences-between-api-v1-and-api-v2
[stripe-500]: https://docs.stripe.com/error-low-level#server-errors
[stripe-webhooks]: https://docs.stripe.com/webhooks#handle-duplicate-events
[adyen]: https://docs.adyen.com/development-resources/api-idempotency/#key-scope-and-validity-time
[paypal]: https://developer.paypal.com/api/rest/reference/idempotency/
[pg-insert]: https://www.postgresql.org/docs/current/sql-insert.html
[pg-iso]: https://www.postgresql.org/docs/current/transaction-iso.html#XACT-READ-COMMITTED
[brandur]: https://brandur.org/idempotency-keys
