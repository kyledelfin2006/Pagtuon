# Resource-oriented design

**After this lesson you can:**

- tell a resource from its representation
- design clear URIs for collections, items and relationships
- choose the right method, also for actions such as "refund"
- filter, sort and paginate a collection
- judge how "RESTful" an API really is

**Before you start:** know what JSON looks like, and that an HTTP request has a method, a URI, headers and sometimes a body.

## The essentials

A payments team adds one endpoint for each thing the app needs:

```text
POST /doPayment
POST /getPaymentList
POST /getPaymentList2
GET  /cancelPayment?id=81
```

Each name must be learned separately. Nobody remembers how `getPaymentList2` differs from the first. The last one is dangerous: `GET` is meant for reading, so a link preview or a crawler that opens it could cancel a payment.

**Resource-oriented design** starts from the things, not the actions. Name the things with URIs, and let the HTTP method say what to do:

| Request | Meaning |
|---|---|
| `GET /payments` | List payments |
| `POST /payments` | Create a payment |
| `GET /payments/81` | Read payment 81 |
| `PATCH /payments/81` | Change part of payment 81 |
| `DELETE /payment-links/42` | Remove payment link 42 |

Three terms to know:

- A **resource** is anything worth naming: a payment, a customer, the list of today's payments.
- A **collection** is a resource that contains others, such as `/payments`. An **item** is one of them, such as `/payments/81`.
- A **representation** is what travels over the network: the resource described in a format such as JSON.

Once you know that customers live at `/customers`, you can guess how to list them, read one and add one. That is the main benefit: a few rules replace a long list of names.

That is enough for the quick check. The rest of the lesson covers the harder choices.

## Resources and representations

HTTP [doesn't limit what a resource can be][9110-resource]. It is simply the target of a request.

Roy Fielding, who defined REST, describes a resource as a [concept that stays the same while its value changes][fielding-resource]. "The latest exchange rate" and "the exchange rate of 1 May" are two resources. On 1 May they have the same value, but they mean different things.

You never receive the resource itself. You receive a [representation][9110-representation]: data plus information about that data. One resource can have several, for example JSON for the app and CSV for the accountant.

So a resource doesn't have to match a table in your database. Google's guide calls copying the database structure into the API [an anti-pattern][aip-121], because every change to a table would then break your clients.

## Designing URIs

### What the standards say

Less than most people expect. The URI standard defines the parts:

- The **path** usually holds [hierarchical data][3986-path], in segments separated by `/`.
- The **query**, after `?`, holds [data that isn't hierarchical][3986-query]. It is part of the identifier, so `/payments` and `/payments?status=failed` are different.
- Paths are [case-sensitive][9110-case]. `/Payments` and `/payments` are different.
- No rule says that `/payments` and `/payments/` are the same. Choose one form.

The standards also tell you to keep [sensitive data out of URIs][9110-sensitive], because URIs end up in logs and browser histories.

They say nothing about plural nouns. That is convention.

### What the guides say

| Guide | Collections | Words in the path | Verbs in the path |
|---|---|---|---|
| Google | [Plural][aip-122] | [`camelCase`][aip-122] | [After a colon][aip-136] |
| Azure | [Plural][azure-url] | [`kebab-case` preferred][azure-case] | [After a colon][azure-action] |
| Zalando | [Plural][zalando-plural] | [`kebab-case`][zalando-names] | [Never][zalando-verbs] |
| Stripe | [Plural][stripe-refund] | [`snake_case`][stripe-cancel] | [As the last segment][stripe-cancel] |

They agree on plural nouns and on little else. Follow the style your API already has. Consistency helps your users more than the "best" choice.

### Nesting

Nesting shows that one thing belongs to another:

```text
GET /payments/81/receipts
```

It becomes a problem when it grows:

```text
GET /customers/7/accounts/3/payments/81/receipts/2
```

The client must know four ids to get one receipt. Microsoft advises [nothing deeper than collection, item, collection][ms-naming]. Zalando allows [up to three levels][zalando-nesting] below the first.

A useful rule from [Zalando's guide][zalando-nesting-own]: nest when the child can only be reached through its parent. If it has its own unique id, give it its own place and filter:

```text
GET /payments?customer=7
```

### Ids

Clients should treat an id as text without meaning. Azure tells them [never to take ids apart][azure-ids]. Zalando warns that counting numbers [can reveal business data][zalando-ids], such as how many orders you get.

An id that is hard to guess is still not a permission check. Always check that the caller may see the item.

## Choosing the method

| Method | Meaning | On a collection | On an item |
|---|---|---|---|
| [`GET`][9110-get] | Read | List or search | Read one |
| [`POST`][9110-post] | Process this in your own way | Create an item | Start an action |
| [`PUT`][9110-put] | Make the state exactly this | Rarely useful | Create or replace |
| [`PATCH`][5789] | Apply these changes | Rarely useful | Change some fields |
| [`DELETE`][9110-delete] | Remove | Rarely wanted | Remove one |

The meanings come from the standards. The columns for collections and items are the usual way to apply them.

### Creating: POST or PUT?

The difference is who chooses the URI. If the server does, it [should be `POST`][9110-put]:

```http
POST /payments HTTP/1.1
Host: api.example.com
Content-Type: application/json

{ "receiver": "acc_72", "amount": 500, "currency": "PHP" }
```

```http
HTTP/1.1 201 Created
Location: /payments/81
Content-Type: application/json

{ "id": "81", "receiver": "acc_72", "amount": 500, "currency": "PHP", "status": "pending" }
```

After creating something with `POST`, the server [should answer `201` with a `Location`][9110-post] that points to it.

If the client knows the URI, `PUT` works. The server [must answer `201`][9110-put] when the `PUT` created the resource, and `200` or `204` when it replaced one.

**A common trap:** `PUT` replaces the whole state. If you send only the changed fields, you are saying that the others should go. Use `PATCH` for a partial change. Its body needs a [format that describes changes][5789], such as [JSON Merge Patch][7396].

### Reading with a long query: QUERY

`GET` puts the search in the URI, where it can become too long or end up in logs. For years, teams used `POST /payments/search` instead, but `POST` doesn't tell anyone that the request only reads.

In June 2026, [RFC 10008][10008] added a method for this. `QUERY` carries the search in its body, and it is safe to repeat and can be cached:

```http
QUERY /payments HTTP/1.1
Host: api.example.com
Content-Type: application/json
Accept: application/json

{ "status": ["failed", "pending"], "minimumAmount": 1000 }
```

The method is new, so check that your framework, proxies and clients support it. For ordinary filters, `GET` is still the simplest choice.

## Actions that don't fit

How do you refund a payment? Refunding is a verb, and there is no `REFUND` method. This is where the guides disagree most.

**1. Turn the action into a thing.** A refund has its own amount, date and status, and one payment can have several. So it is a resource, and [Stripe][stripe-refund] treats it as one:

```http
POST /refunds HTTP/1.1
Host: api.example.com
Content-Type: application/json

{ "payment": "81", "amount": 200 }
```

**2. Add an action to the item.** Google and Azure write a verb after a colon, as in [`POST /payments/81:cancel`][aip-136]. Stripe uses a last segment, as in [`/cancel`][stripe-cancel]. Zalando [avoids both][zalando-actions] and would create a cancellation.

**3. Change a field.** `PATCH` with `{ "status": "cancelled" }` looks simple. But it suggests that any status can be set, and it hides that cancelling does more than change a word. Google advises [against changing a state this way][aip-216].

To decide, ask:

1. Does the action produce something with its own data or history? Make it a resource.
2. Is it a plain edit? Use `PATCH`.
3. Is it a guarded step with side effects? Use an action with `POST`, in the style of your API.

Whatever you choose, never use `GET` for it. If a URI can trigger a change, the standard says that the owner [must disable that for safe methods][9110-safe].

## Working with collections

### Filtering and sorting

Use the query part of the URI:

```http
GET /payments?status=failed&sort=-created_at HTTP/1.1
Host: api.example.com
```

The minus sign for descending order is [Zalando's convention][zalando-sort]. Other APIs use names such as `order_by`. No standard defines these parameters, so document yours, and refuse the ones you don't know instead of ignoring them.

### Pagination

A collection that returns everything works until it has a million items. Add pages from the first version, because [adding them later breaks clients][aip-158-late] that expect the full list.

**Offset:** `GET /payments?limit=20&offset=40` skips 40 items and returns 20.

- It is easy to understand, and users can jump to any page.
- If a payment is added while someone is reading, items move, and one can be [shown twice or missed][zalando-paging].
- It gets slow far into the list, because the database still [reads the rows it skips][winand].

**Cursor:** the server returns a marker for where to continue.

```http
GET /payments?limit=2 HTTP/1.1
Host: api.example.com
```

```http
HTTP/1.1 200 OK
Content-Type: application/json
Link: </payments?limit=2&cursor=b3JkXzc>; rel="next"

{ "items": [{ "id": "84" }, { "id": "83" }] }
```

- It stays fast, and new items don't shift the pages.
- Users can't jump to page 50.
- Clients must treat the cursor as [text without meaning][aip-158-opaque], so that you can change how it works.

`Link` is a [standard header][8288], and `next` is a [registered name][iana-links] for the next part of a series. Many APIs put the link in the body instead. A cursor doesn't promise perfection either: Azure requires teams to [document that items may be skipped or repeated][azure-paging] unless they prevent it.

## Content negotiation

One resource can have several formats. The client asks with `Accept`, and each message states its own format with `Content-Type`:

```http
GET /payments/81 HTTP/1.1
Host: api.example.com
Accept: text/csv, application/json;q=0.5
```

```http
HTTP/1.1 200 OK
Content-Type: text/csv
Vary: Accept

id,amount,currency
81,500,PHP
```

[`q`][9110-q] is a preference from 0 to 1. Here the client prefers CSV and also accepts JSON. [`Vary`][9110-vary] tells caches that the answer depends on `Accept`.

- `415` means "I can't read the format **you sent**".
- `406` means "I can't produce a format **you accept**". It is optional: the server [may ignore `Accept`][9110-accept-missing] and send what it has.

## Hypermedia and maturity

Leonard Richardson sorted web APIs into levels, which Martin Fowler [described in 2010][fowler]:

| Level | What it adds | Example |
|---|---|---|
| 0 | One URI for everything | `POST /api` with the action in the body |
| 1 | Resources | `POST /payments/81` for everything about that payment |
| 2 | Methods and status codes | `GET /payments/81`, `404` if it is missing |
| 3 | Links that say what can be done next | See below |

```json
{
  "id": "81",
  "status": "pending",
  "links": [
    { "rel": "self", "href": "/payments/81" },
    { "rel": "cancel", "href": "/payments/81/cancel" }
  ]
}
```

At level 3, called **hypermedia**, the client doesn't build URIs. It follows the links. If the `cancel` link is missing, the payment can't be cancelled.

**Is an API without links REST?** The sources disagree:

- Fielding says no. In 2008 he wrote that an API that isn't [driven by hypertext][fielding-hypertext] should not be called REST.
- Zalando requires level 2 and [doesn't generally recommend level 3][zalando-hateoas], because it adds complexity for little gain in their experience.
- Fowler says that the levels are a [way to learn, not a definition of REST][fowler-meaning].

In daily work, "REST API" usually means level 2. That is a useful style. Just know that the person who coined the term means more by it.

## Trade-offs

- **Small or large resources?** Many small ones force the app to [send many requests][ms-chatty]. Large ones send data that nobody needs.
- **Guessable or flexible URIs?** If clients build URIs themselves, you can't change them freely. Links avoid that, but clients must be written to follow them.
- **Pure or practical?** An honest `POST /payments/81/cancel` is better than a resource that nobody understands.

## Common mistakes

- Verbs for normal operations, such as `/createPayment`. The method already says it.
- Changing data with `GET`.
- `PUT` with only the changed fields.
- One resource for each database table.
- Deep nesting that needs four ids.
- Lists without pages.
- Mixing styles, such as `/payments` next to `/customer`.

## Summary

- Name things with URIs and let the method say what to do.
- Clients exchange representations, not the resource itself.
- Standards define the meaning of methods and the parts of a URI. Plural nouns, casing and nesting depth are conventions.
- When an action has its own data, make it a resource.
- Paginate from the first version.
- Most "REST APIs" are level 2. Fielding's REST also needs hypermedia.

## Exercises

1. Redesign these: `POST /getCustomer?id=7`, `GET /deletePaymentLink?id=42`, `POST /updateCustomerEmail`.
2. A customer can dispute a payment, add evidence to the dispute, and withdraw it. Is a dispute a field, an action or a resource?
3. A client sends `PUT /customers/7` with `{ "email": "nena@example.com" }`. The customer had a name and a phone number. What should happen to them?
4. A list uses offset pages, newest first, 20 per page. While someone reads page 1, three payments arrive. What will they see on page 2?
5. A colleague says: "REST forbids verbs in URLs." Is that right?

### Answers

1. `GET /customers/7`, `DELETE /payment-links/42`, and `PATCH /customers/7` with the new email in the body.
2. **A resource.** It has its own data, history and status. For example, `POST /disputes` creates it, `POST /disputes/5/evidence` adds evidence, and `POST /disputes/5/withdraw` or a withdrawal resource ends it.
3. **They should be gone.** `PUT` says that the state is now exactly this. A server may also refuse the request because required fields are missing. The client wanted `PATCH`.
4. **Three payments again.** The new ones pushed the last three of page 1 onto page 2. A cursor avoids this.
5. **No.** No standard in this lesson says so, and Google, Azure and Stripe all use verbs for some actions. It is a house rule at Zalando, for example.

## References

All sources were opened on 26 December 2026.

**Standards**

- [RFC 9110: HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110.html), Internet Standard
- [RFC 3986: URI Generic Syntax](https://www.rfc-editor.org/rfc/rfc3986.html), Internet Standard
- [RFC 5789: PATCH Method for HTTP](https://www.rfc-editor.org/rfc/rfc5789.html), Proposed Standard
- [RFC 7396: JSON Merge Patch][7396], Proposed Standard
- [RFC 8288: Web Linking](https://www.rfc-editor.org/rfc/rfc8288.html), Proposed Standard
- [RFC 10008: The HTTP QUERY Method](https://www.rfc-editor.org/rfc/rfc10008.html), Proposed Standard
- [IANA Link Relations][iana-links]

**Where REST comes from**

- Roy Fielding: [Architectural Styles and the Design of Network-based Software Architectures, chapter 5](https://roy.gbiv.com/pubs/dissertation/rest_arch_style.htm) and [REST APIs must be hypertext-driven][fielding-hypertext]
- Martin Fowler: [Richardson Maturity Model][fowler]

**Guides, which are conventions**

- Google API Improvement Proposals: [121](https://google.aip.dev/121), [122](https://google.aip.dev/122), [136](https://google.aip.dev/136), [158](https://google.aip.dev/158), [216](https://google.aip.dev/216)
- Microsoft: [Web API design best practices](https://learn.microsoft.com/en-us/azure/architecture/best-practices/api-design) and [Azure REST API Guidelines](https://github.com/microsoft/api-guidelines/blob/vNext/azure/Guidelines.md)
- [Zalando RESTful API Guidelines](https://opensource.zalando.com/restful-api-guidelines/)
- Stripe API: [Refunds][stripe-refund] and [Cancel a PaymentIntent][stripe-cancel]
- Markus Winand: [We need tool support for keyset pagination][winand]

[9110-resource]: https://www.rfc-editor.org/rfc/rfc9110.html#section-3.1
[9110-representation]: https://www.rfc-editor.org/rfc/rfc9110.html#section-3.2
[9110-case]: https://www.rfc-editor.org/rfc/rfc9110.html#section-4.2.3
[9110-sensitive]: https://www.rfc-editor.org/rfc/rfc9110.html#section-17.9
[9110-safe]: https://www.rfc-editor.org/rfc/rfc9110.html#section-9.2.1
[9110-get]: https://www.rfc-editor.org/rfc/rfc9110.html#section-9.3.1
[9110-post]: https://www.rfc-editor.org/rfc/rfc9110.html#section-9.3.3
[9110-put]: https://www.rfc-editor.org/rfc/rfc9110.html#section-9.3.4
[9110-delete]: https://www.rfc-editor.org/rfc/rfc9110.html#section-9.3.5
[9110-q]: https://www.rfc-editor.org/rfc/rfc9110.html#section-12.4.2
[9110-accept-missing]: https://www.rfc-editor.org/rfc/rfc9110.html#section-12.4.1
[9110-vary]: https://www.rfc-editor.org/rfc/rfc9110.html#section-12.5.5
[3986-path]: https://www.rfc-editor.org/rfc/rfc3986.html#section-3.3
[3986-query]: https://www.rfc-editor.org/rfc/rfc3986.html#section-3.4
[5789]: https://www.rfc-editor.org/rfc/rfc5789.html#section-2
[7396]: https://www.rfc-editor.org/rfc/rfc7396.html
[8288]: https://www.rfc-editor.org/rfc/rfc8288.html#section-3
[10008]: https://www.rfc-editor.org/rfc/rfc10008.html#section-1
[iana-links]: https://www.iana.org/assignments/link-relations/link-relations.xhtml
[fielding-resource]: https://roy.gbiv.com/pubs/dissertation/rest_arch_style.htm#sec_5_2_1_1
[fielding-hypertext]: https://roy.gbiv.com/untangled/2008/rest-apis-must-be-hypertext-driven
[fowler]: https://martinfowler.com/articles/richardsonMaturityModel.html
[fowler-meaning]: https://martinfowler.com/articles/richardsonMaturityModel.html#TheMeaningOfTheLevels
[aip-121]: https://google.aip.dev/121#resources
[aip-122]: https://google.aip.dev/122#collection-identifiers
[aip-136]: https://google.aip.dev/136#guidance
[aip-158-late]: https://google.aip.dev/158#backwards-compatibility
[aip-158-opaque]: https://google.aip.dev/158#opacity
[aip-216]: https://google.aip.dev/216#output-only
[azure-url]: https://github.com/microsoft/api-guidelines/blob/vNext/azure/Guidelines.md#http-url-pattern
[azure-case]: https://github.com/microsoft/api-guidelines/blob/vNext/azure/Guidelines.md#http-url-casing
[azure-action]: https://github.com/microsoft/api-guidelines/blob/vNext/azure/Guidelines.md#actions-url-pattern-for-resource-action
[azure-ids]: https://github.com/microsoft/api-guidelines/blob/vNext/azure/Guidelines.md#json-field-values-ids
[azure-paging]: https://github.com/microsoft/api-guidelines/blob/vNext/azure/Guidelines.md#collections-document-pagination-reliability
[ms-naming]: https://learn.microsoft.com/en-us/azure/architecture/best-practices/api-design#resource-uri-naming-conventions
[ms-chatty]: https://learn.microsoft.com/en-us/azure/architecture/antipatterns/chatty-io/
[zalando-names]: https://opensource.zalando.com/restful-api-guidelines/#129
[zalando-plural]: https://opensource.zalando.com/restful-api-guidelines/#134
[zalando-verbs]: https://opensource.zalando.com/restful-api-guidelines/#141
[zalando-nesting]: https://opensource.zalando.com/restful-api-guidelines/#147
[zalando-nesting-own]: https://opensource.zalando.com/restful-api-guidelines/#145
[zalando-ids]: https://opensource.zalando.com/restful-api-guidelines/#144
[zalando-actions]: https://opensource.zalando.com/restful-api-guidelines/#138
[zalando-sort]: https://opensource.zalando.com/restful-api-guidelines/#137
[zalando-paging]: https://opensource.zalando.com/restful-api-guidelines/#160
[zalando-hateoas]: https://opensource.zalando.com/restful-api-guidelines/#163
[stripe-refund]: https://docs.stripe.com/api/refunds/create
[stripe-cancel]: https://docs.stripe.com/api/payment_intents/cancel
[winand]: https://use-the-index-luke.com/no-offset
