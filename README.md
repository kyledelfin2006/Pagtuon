# Pagtuon

Train for the job, not just the exam.

Pagtuon teaches backend engineering through workplace scenarios. Learners read a group chat, look at the evidence,
fix the problem, and message their colleagues when they need a hint.

## Run it

You need Docker.

1. Copy `.env.example` to `.env` and set `POSTGRES_PASSWORD`. Git ignores `.env`.
2. Start everything:

   ```
   docker compose up --build
   ```

3. Open http://localhost:3000.

## Develop

You need Java 25, Node 24 and Docker.

| Task | Command |
|---|---|
| Database only | `docker compose up -d db` |
| API on port 8080 | `cd backend`, then `./mvnw spring-boot:run` |
| Web app on port 5173 | `cd frontend`, then `npm install` and `npm run dev` |
| Back-end tests | `cd backend`, then `./mvnw verify` |
| Front-end tests | `cd frontend`, then `npm test` |
| Browser test, with the whole stack running | `cd frontend`, then `npx playwright install chromium` and `npm run e2e` |

On Windows use `.\mvnw.cmd` in place of `./mvnw`. Registration is limited to 5 per hour for each address, so repeated
browser tests may need `docker compose restart api`.

## Add content

Lessons and scenarios are files in `content/backend`. They are checked when the API starts and in CI, and a mistake is
reported with its file name. Scenario files start with a number, such as `002-`, which sets the order they unlock in.
A message is part of the group chat unless it has `"channel": "direct"`.

## Learn how it works

Read [docs/architecture.md](docs/architecture.md). It explains the design and suggests an order for reading the code.
