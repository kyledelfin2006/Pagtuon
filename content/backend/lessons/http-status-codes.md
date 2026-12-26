# HTTP status codes

**After this lesson you can:**

- choose a status code and defend your choice
- tell apart the pairs that people often confuse
- send the headers that belong to a code
- write errors that help both programs and people

**Before you start:** know how methods map to resources (lesson 1).

## The essentials

A payment fails because the balance is too low. The app gets this:

```http
HTTP/1.1 500 Internal Server Error
Content-Type: application/json

{ "message": "Something went wrong" }
```

The customer doesn't know what to do. The app can't help, because it can't tell a low balance from a crash. The team gets an alarm for something that is not a fault.

A **status code** tells the client what happened to its request. The first digit gives the class:

- **2xx: it worked.** `200` OK, `201` Created.
- **4xx: the request can't be fulfilled as sent.** `400` malformed, `401` not logged in, `403` not allowed, `404` not found, `422` understood but it can't be carried out.
- **5xx: the server failed.** `500` is an unexpected error.

To choose between 4xx and 5xx, ask: **who has to act?** If the caller must change something, use 4xx. If your team must fix something, use 5xx. A low balance is not a crash, so it isn't a 5xx.

A good error also says more than the number:

```http
HTTP/1.1 422 Unprocessable Content
Content-Type: application/json

{ "code": "INSUFFICIENT_BALANCE", "message": "Your balance is too low. Cash in and try again." }
```

The **code** is for the app and never changes. The **message** is for the person and can be reworded or translated.

Handle expected cases by name. Log unexpected ones, and never show internal details to the customer.

That is enough for the quick check. The rest of the lesson covers the other classes, the difficult choices and the headers.

## The five classes

| Class | Meaning |
|---|---|
| 1xx | Received, still working. The real answer comes later |
| 2xx | Success |
| 3xx | You need to take another step, often going to another URI |
| 4xx | The request is wrong or can't be fulfilled |
| 5xx | The server failed, although the request seemed valid |

The class matters more than the exact number. A client doesn't have to know every code, but it [must understand the class][9110-codes]. If it gets `471`, which doesn't exist, it treats it as `400`. That is why a wrong class does more harm than a code that is slightly off.

The official list is the [IANA registry][iana-codes]. Don't invent codes that aren't on it.

## The codes that APIs use

### 1xx: wait

You rarely send these yourself. With [`100 Continue`][9110-expect], a client can ask whether the server will accept a large upload before sending it. [`103 Early Hints`][8297] lets a server send some headers early.

### 2xx: it worked

| Code | Use it when |
|---|---|
| [`200 OK`][c200] | It worked, and here is the result |
| [`201 Created`][c201] | Something new exists |
| [`202 Accepted`][c202] | You will do it later. It may still fail |
| [`204 No Content`][c204] | It worked, and there is nothing to send |

`202` needs care, because HTTP has no way to send the final result later. Give the client a place to look:

```http
HTTP/1.1 202 Accepted
Location: /reports/42/status
Retry-After: 5
```

This is a [common pattern][ms-async], not a rule. The standard only says that the response ought to [point to a way to check the status][c202].

### 3xx: go somewhere else

| Code | How long | Can `POST` become `GET`? |
|---|---|---|
| [`301 Moved Permanently`][c301] | For good | Yes |
| [`308 Permanent Redirect`][c308] | For good | No |
| [`302 Found`][c302] | For now | Yes |
| [`307 Temporary Redirect`][c307] | For now | No |
| [`303 See Other`][c303] | | Always: look there with `GET` |

[`304 Not Modified`][c304] is different. It answers "has this changed?" with "no, use your copy".

### 4xx: the caller must act

| Code | Meaning |
|---|---|
| [`400 Bad Request`][c400] | The request is wrong. The general choice |
| [`401 Unauthorized`][c401] | No valid login |
| [`403 Forbidden`][c403] | Understood, but refused |
| [`404 Not Found`][c404] | Nothing here, or the server won't say |
| [`405 Method Not Allowed`][c405] | This resource doesn't support that method |
| [`406 Not Acceptable`][c406] | No format that you accept |
| [`409 Conflict`][c409] | Clashes with the current state |
| [`410 Gone`][c410] | It's gone, probably for good |
| [`412 Precondition Failed`][c412] | A condition in your headers was false |
| [`413 Content Too Large`][c413] | The body is too big |
| [`415 Unsupported Media Type`][c415] | The format you sent isn't supported |
| [`422 Unprocessable Content`][c422] | Readable, but it can't be carried out |
| [`428 Precondition Required`][c428] | Send a condition, such as `If-Match` |
| [`429 Too Many Requests`][c429] | Slow down |

### 5xx: the server must act

| Code | Meaning |
|---|---|
| [`500 Internal Server Error`][c500] | Something unexpected happened |
| [`501 Not Implemented`][c501] | The server doesn't support this at all |
| [`502 Bad Gateway`][c502] | A server behind this one gave an invalid answer |
| [`503 Service Unavailable`][c503] | Overloaded or in maintenance, for now |
| [`504 Gateway Timeout`][c504] | A server behind this one didn't answer in time |

## Pairs that people confuse

### 401 or 403?

- **`401`: I don't know who you are.** Log in, or log in again, and retry.
- **`403`: I understood, and the answer is no.** Sending the same login again [won't help][c403].

The name "Unauthorized" is misleading, because `401` is about proving who you are.

A `403` can reveal that something exists. If that is a secret, the server [may answer `404` instead][c403]. GitHub [does this for private repositories][github-404]. Google [prefers `403` for both cases][aip-211], because `404` makes problems harder to find. Either way, "missing" and "forbidden" must look exactly the same, or the difference gives it away.

### 400 or 422?

[`422`][c422] means that the format and syntax are fine, but the instructions can't be processed. [`400`][c400] is broader. Broken syntax is only one of its examples.

So for a readable request with a negative amount, **both are correct**, and real APIs disagree:

| API | Invalid field |
|---|---|
| [Google][google-codes], [Azure][azure-validation], [Stripe][stripe-errors] | `400` |
| [GitHub][github-422] | `422` |
| [Zalando][zalando-422] | `400`, and advises against `422` |

No standard requires `422` for validation. Choose one, write it down, and use it everywhere.

### What about a low balance?

The request is perfect, and the rules still say no. There is no agreed answer:

| Choice | Reasoning | Seen at |
|---|---|---|
| `422` | The instructions can't be carried out | [PayPal][paypal-codes], for business rules |
| `409` | It clashes with the current state | [Azure][azure-errors], for state problems |
| `402` | Payment required | [Stripe][stripe-errors], for valid requests that fail |
| `400` | The general choice | [Zalando][zalando-400], for business rules |

`402` looks perfect, but [MDN][mdn-402] notes that it has no standard use. Pagtuon's scenarios use `422`. The other choices can be defended too, but `500` can't: nothing in the server broke.

### 301 or 308, 302 or 307?

First ask whether the move is permanent. Then ask whether the method must survive.

After `301` or `302`, a client [may change `POST` to `GET`][c301], and [browsers do][mdn-301]. The body is lost, so a moved payment endpoint would receive a `GET` and create nothing. `307` and `308` keep the method.

| Move | May change `POST` to `GET` | Keeps the method |
|---|---|---|
| **Permanent** | `301` | `308` |
| **Temporary** | `302` | `307` |

A detail for the curious: the text of RFC 9110 forgot to forbid the change for `308`. A [verified correction][9110-errata] adds it.

### 404 or 410?

`404` doesn't say whether the resource will come back. [`410`][c410] says that it's gone, probably for good. You never have to use `410`, but it helps clients to stop asking.

Send `404` only when you know that the thing isn't there. If you couldn't check, for example because the storage didn't answer, that is a 5xx. The difference lasts longer than the failure, because caches [may keep a `404`][c404] unless you tell them not to.

### 409, 412 or 428?

All three can protect against two people changing the same thing:

- `428`: you sent no condition, and I require one.
- `412`: you sent a condition, and it was false.
- `409`: no condition was involved, but your change clashes with the current state. For example, the payment is already cancelled.

### 502, 503 or 504?

- `502`: the server behind me gave a bad answer.
- `504`: the server behind me gave no answer in time.
- `503`: I can't handle this right now.

After a `502` or `504`, the work may still have been done. Lesson 4 explains how to retry safely.

## Headers that belong to a code

| Header | With | Rule |
|---|---|---|
| [`WWW-Authenticate`][h-www] | `401` | Required |
| [`Allow`][h-allow] | `405` | Required |
| [`Location`][h-location] | `201` after `POST` | Recommended |
| [`Location`][c301] | `301`, `302`, `307`, `308` | Recommended |
| [`Retry-After`][h-retry] | [`429`][c429], [`503`][c503] | Optional |

"Required" means that the standard says **must**. `Allow` lists the methods that would work:

```http
HTTP/1.1 405 Method Not Allowed
Allow: GET, HEAD, PATCH
```

`WWW-Authenticate` says how to log in:

```http
HTTP/1.1 401 Unauthorized
WWW-Authenticate: Bearer realm="payments"
```

`Retry-After` takes [seconds or a date][h-retry]:

```http
HTTP/1.1 503 Service Unavailable
Retry-After: 120
```

## Error bodies

A number can't say **which** field is wrong. The standard says that a 4xx or 5xx response [should explain the error][c4xx].

[RFC 9457][9457] defines a common format called **Problem Details**:

```http
HTTP/1.1 422 Unprocessable Content
Content-Type: application/problem+json

{
  "type": "https://api.example.com/problems/insufficient-balance",
  "title": "Your balance is too low",
  "status": 422,
  "detail": "You need 500 pesos, but your balance is 320 pesos.",
  "instance": "/payments/attempts/9f2c",
  "code": "INSUFFICIENT_BALANCE"
}
```

| Member | Purpose |
|---|---|
| [`type`][p-type] | A URI that identifies the kind of problem. Programs should use this one |
| [`title`][p-title] | A short summary that stays the same for this type |
| [`status`][p-status] | A copy of the status code. It must match the real one |
| [`detail`][p-detail] | Help for this one case. Programs shouldn't read it |
| [`instance`][p-instance] | Identifies this one occurrence |

All of them are optional. You may add your own, like `code` above, and clients [must ignore members they don't know][p-extensions].

**Do you have to use it?** No. Google, Azure and Stripe each have their own format, and Pagtuon's API uses a simple `code` and `message`. What good formats share is a stable value for programs and a separate text for people. For a new public API, the standard format saves you from inventing one.

### Don't say too much

- For mistakes the caller can fix, be precise: name the field and the limit.
- For a `500`, be vague: apologize, and give a number that support can look up. Keep the details in your logs.

OWASP warns against sending [technical details such as call stacks][owasp-errors]. They help attackers and nobody else.

## How to choose

Take the first line that fits. The order is our summary, not a standard.

1. Too many requests, or overloaded? `429` or `503`.
2. Can't read the request? `400`, or `415` for an unknown format.
3. No valid login? `401`.
4. Not allowed? `403`, or `404` if its existence is secret.
5. Not there? `404`.
6. A field is wrong? `400` or `422`, whichever your API uses.
7. A condition header was false? `412`.
8. Clashes with the state, or breaks a business rule? `409` or `422`, as documented.
9. It worked? `201` for something new, `202` for later, `204` for nothing to send, otherwise `200`.
10. Something you didn't expect? `500`.

Then check your choice: would a client that knows **only the class** do the right thing?

## Common mistakes

- **`200` with an error inside.** Clients, caches and monitoring all believe that it worked. Some systems do this on purpose, such as [Adyen for refused payments][adyen-200], but then every client has to know.
- **`500` for expected cases.** Real faults get lost among false alarms.
- **`404` for an empty list.** The list exists and is empty: `200` with `[]`.
- **`401` without `WWW-Authenticate`**, or `405` without `Allow`. The standard requires both.
- **Programs that read the message.** The first rewording breaks them. Give them a stable code.
- **"A 4xx should never be retried."** A `429` is meant to be retried later.

## Summary

- The class matters most. 4xx: the caller acts. 5xx: you act.
- `401` is about who you are, `403` about what you may do.
- `400` and `422` are both fine for validation. Be consistent.
- `307` and `308` keep the method. `301` and `302` may not.
- Give programs a stable code and people a clear message.

## Exercises

Choose a code, and name any header that belongs to it.

1. A customer's login expired an hour ago, and they ask for their balance.
2. Someone sends `DELETE /payments/81`, but payments can never be deleted.
3. `POST /payments` with `{ "amount": "five hundred" }`.
4. You move `POST /payments` to `POST /v2/payments` for good.
5. The bank behind your API doesn't answer within 30 seconds.
6. `GET /payments?status=failed`, and no payment has failed.
7. A customer asks for someone else's payment.

### Answers

1. **`401`** with `WWW-Authenticate`. The login is no longer valid, and logging in again helps.
2. **`405`** with `Allow`, for example `Allow: GET, HEAD`. It isn't `403`, because nobody can do this.
3. **`400` or `422`**, whichever your API uses for invalid fields. The JSON is readable, but the value isn't a number.
4. **`308`** with `Location`. With `301`, the `POST` could turn into a `GET`.
5. **`504`**. Your server waited for another one. The payment may still have gone through, so don't tell the customer that it failed.
6. **`200`** with an empty list. The search worked.
7. **`403`**, or **`404`** if you don't want to confirm that the payment exists. Use the same choice everywhere.

## References

All sources were opened on 26 December 2026.

**Standards**

- [RFC 9110: HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110.html), Internet Standard, and its [errata][9110-errata]
- [RFC 9457: Problem Details for HTTP APIs][9457], Proposed Standard
- [RFC 6585: Additional HTTP Status Codes](https://www.rfc-editor.org/rfc/rfc6585.html), Proposed Standard
- [RFC 8297: Early Hints][8297], Proposed Standard
- [IANA HTTP Status Code Registry][iana-codes]

**Guides and product documentation, which are conventions**

- Google: [Error codes][google-codes] and [AIP-211, Authorization checks][aip-211]
- Microsoft: [Azure REST API Guidelines](https://github.com/microsoft/api-guidelines/blob/vNext/azure/Guidelines.md), [Considerations for Service Design][azure-errors] and [Asynchronous Request-Reply][ms-async]
- [Stripe: Errors][stripe-errors]
- [GitHub: Troubleshooting the REST API][github-422]
- [Zalando RESTful API Guidelines](https://opensource.zalando.com/restful-api-guidelines/)
- [PayPal: API responses][paypal-codes]
- [Adyen: Refusal reasons][adyen-200]
- [OWASP: REST Security Cheat Sheet][owasp-errors]
- MDN: [301][mdn-301] and [402][mdn-402]

[9110-codes]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15
[9110-expect]: https://www.rfc-editor.org/rfc/rfc9110.html#section-10.1.1
[9110-errata]: https://www.rfc-editor.org/errata/rfc9110
[8297]: https://www.rfc-editor.org/rfc/rfc8297.html
[9457]: https://www.rfc-editor.org/rfc/rfc9457.html
[iana-codes]: https://www.iana.org/assignments/http-status-codes/http-status-codes.xhtml
[c200]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.3.1
[c201]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.3.2
[c202]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.3.3
[c204]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.3.5
[c301]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.4.2
[c302]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.4.3
[c303]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.4.4
[c304]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.4.5
[c307]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.4.8
[c308]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.4.9
[c4xx]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5
[c400]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.1
[c401]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.2
[c403]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.4
[c404]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.5
[c405]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.6
[c406]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.7
[c409]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.10
[c410]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.11
[c412]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.13
[c413]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.14
[c415]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.16
[c422]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.21
[c428]: https://www.rfc-editor.org/rfc/rfc6585.html#section-3
[c429]: https://www.rfc-editor.org/rfc/rfc6585.html#section-4
[c500]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.6.1
[c501]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.6.2
[c502]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.6.3
[c503]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.6.4
[c504]: https://www.rfc-editor.org/rfc/rfc9110.html#section-15.6.5
[h-www]: https://www.rfc-editor.org/rfc/rfc9110.html#section-11.6.1
[h-allow]: https://www.rfc-editor.org/rfc/rfc9110.html#section-10.2.1
[h-location]: https://www.rfc-editor.org/rfc/rfc9110.html#section-9.3.3
[h-retry]: https://www.rfc-editor.org/rfc/rfc9110.html#section-10.2.3
[p-type]: https://www.rfc-editor.org/rfc/rfc9457.html#section-3.1.1
[p-status]: https://www.rfc-editor.org/rfc/rfc9457.html#section-3.1.2
[p-title]: https://www.rfc-editor.org/rfc/rfc9457.html#section-3.1.3
[p-detail]: https://www.rfc-editor.org/rfc/rfc9457.html#section-3.1.4
[p-instance]: https://www.rfc-editor.org/rfc/rfc9457.html#section-3.1.5
[p-extensions]: https://www.rfc-editor.org/rfc/rfc9457.html#section-3.2
[ms-async]: https://learn.microsoft.com/en-us/azure/architecture/patterns/asynchronous-request-reply
[google-codes]: https://github.com/googleapis/googleapis/blob/master/google/rpc/code.proto
[aip-211]: https://google.aip.dev/211#guidance
[azure-validation]: https://github.com/microsoft/api-guidelines/blob/vNext/azure/Guidelines.md#http-parameter-validation
[azure-errors]: https://github.com/microsoft/api-guidelines/blob/vNext/azure/ConsiderationsForServiceDesign.md#errors
[stripe-errors]: https://docs.stripe.com/api/errors
[github-404]: https://docs.github.com/en/rest/using-the-rest-api/troubleshooting-the-rest-api#404-not-found-for-an-existing-resource
[github-422]: https://docs.github.com/en/rest/using-the-rest-api/troubleshooting-the-rest-api#validation-failed
[zalando-400]: https://opensource.zalando.com/restful-api-guidelines/#status-code-400
[zalando-422]: https://opensource.zalando.com/restful-api-guidelines/#status-code-422
[paypal-codes]: https://developer.paypal.com/api/rest/responses/#http-status-codes
[adyen-200]: https://docs.adyen.com/development-resources/refusal-reasons
[owasp-errors]: https://cheatsheetseries.owasp.org/cheatsheets/REST_Security_Cheat_Sheet.html#error-handling
[mdn-301]: https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/301
[mdn-402]: https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/402
