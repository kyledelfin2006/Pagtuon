# Pagtuon

Train for the job, not just the exam.

Pagtuon teaches backend engineering through workplace scenarios. Learners read a group chat, look at the evidence,
fix the problem, and message their colleagues when they need a hint.

## Quick start

You need [Docker](https://www.docker.com/products/docker-desktop/).

1. Copy `.env.example` to `.env`, then set `POSTGRES_PASSWORD` in it to any password. Git ignores `.env`.
2. Start everything:

   ```
   docker compose up -d --build
   ```

3. Open http://localhost:3000 and log in with a demo account.

## Demo accounts

| Role | Email | Password | Can do |
|---|---|---|---|
| Learner (`USER`) | `learner@pagtuon.test` | `demo-learner` | Play scenarios, take lessons and track their own progress |
| Admin (`ADMIN`) | `admin@pagtuon.test` | `demo-admin` | The same, plus access to `/api/admin/**`, which has no endpoints or pages yet |

The API creates these accounts when it starts with `DEMO_USERS=true`, which `.env.example` sets. You can also register
your own account, which is always a learner. The passwords are public, so production never creates these accounts.

## Environments

| File | What it is for |
|---|---|
| `compose.yaml` | The base: everything both environments share. Not used by itself |
| `compose.demo.yaml` | Demo: trying things out and reproducing problems on your own computer |
| `compose.prod.yaml` | Production |

Both environments run the same images and differ only here:

| | Demo | Production |
|---|---|---|
| Demo accounts | Yes | Never |
| Ports open on the computer | Web app 3000, API 8080, database 5433 | Web app 3000 |
| Restarts by itself after a crash or reboot | No | Yes |
| Log files | Not limited | Limited in size |
| Database volume | `pagtuon_db-data` | `pagtuon-prod_db-data` |

`COMPOSE_FILE` in `.env` chooses the environment for every `docker compose` command. `.env.example` chooses the demo. If
your `.env` is older, copy the `COMPOSE_PATH_SEPARATOR` and `COMPOSE_FILE` lines from `.env.example`.

### Run production

1. On the server, copy `.env.example` to `.env`, set a strong `POSTGRES_PASSWORD`, and change this line:

   ```
   COMPOSE_FILE=compose.yaml:compose.prod.yaml
   ```

2. Start it with `docker compose up -d --build`. The everyday commands below now apply to production.
3. The web app listens only on the server itself, so put a proxy with HTTPS in front of port 3000. First set up the
   realip module in `frontend/nginx/default.conf`; otherwise all visitors share one address and one rate limit.

To try production on your own computer while the demo runs, choose the files in the command and use another port. In
PowerShell:

```powershell
$env:WEB_PORT=3100; docker compose -f compose.yaml -f compose.prod.yaml up -d --build; Remove-Item Env:WEB_PORT
```

## Everyday commands

| Task | Command |
|---|---|
| Start | `docker compose up -d` |
| Start after changing code | `docker compose up -d --build` |
| See what is running | `docker compose ps` |
| Read the API logs | `docker compose logs api` |
| Stop and keep the data | `docker compose down` |
| Stop and **delete all accounts and progress** | `docker compose down -v` |

## Develop

You need Java 25, Node 24 and Docker. On Windows use `.\mvnw.cmd` in place of `./mvnw`.

1. Start only the database. The API in Docker must be stopped, because both use port 8080.

   ```
   docker compose stop api web
   docker compose up -d db
   ```

2. Start the API on port 8080. In IntelliJ, run `PagtuonApplication`. In a terminal:

   ```
   cd backend
   ./mvnw spring-boot:run
   ```

3. In another terminal, start the web app:

   ```
   cd frontend
   npm install
   npm run dev
   ```

4. Open http://localhost:5173. Port 8080 serves only the API, so opening it in a browser shows `UNAUTHENTICATED`.

### Test

| Tests | Folder | Command |
|---|---|---|
| Back end (Docker must be running) | `backend` | `./mvnw verify` |
| Front end | `frontend` | `npm test` |
| Browser, with everything running in Docker | `frontend` | `npx playwright install chromium`, then `npm run e2e` |

Registration is limited to 5 per hour for each address, so repeated browser tests may need `docker compose restart api`.

## Add content

Lessons and scenarios are files in `content/backend`. They are checked when the API starts and in CI, and a mistake is
reported with its file name.

- Scenario files start with a number, such as `002-`, which sets the order they unlock in.
- A message is part of the group chat unless it has `"channel": "direct"`.

## Learn how it works

Read [docs/architecture.md](docs/architecture.md). It explains the design and suggests an order for reading the code.
