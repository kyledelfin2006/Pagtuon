# HTTP status codes

A status code tells the client what happened to its request.

- 2xx: it worked. 200 OK, 201 Created.
- 4xx: the request can't be fulfilled as sent. 400 malformed, 401 not logged in,
  403 not allowed, 404 not found, 422 understood but breaks a rule.
- 5xx: the server failed. 500 is an unexpected error.

Return a stable error code for the app and a message for the person:

```json
{ "code": "INSUFFICIENT_BALANCE", "message": "Your balance is too low. Cash in and try again." }
```

Handle expected cases by name. Log unexpected ones, and never show
internal details to the customer.
