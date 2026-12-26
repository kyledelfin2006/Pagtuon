# Continuous integration

GitHub Actions checks every change using [.github/workflows/ci.yml](../.github/workflows/ci.yml).

## When it runs

- On every pull request.
- On every push to `main`, which includes merging a pull request.

## The jobs

The five jobs run in parallel on separate Ubuntu machines. One failing does not stop the others.

| Job | Question it answers | What it runs | Needs |
|---|---|---|---|
| `content` | Are the lessons and scenarios valid? | `RealContentTest` | Java 25 |
| `backend` | Does the Java code build and pass its tests? | `mvnw verify` | Java 25, Docker |
| `frontend` | Is the web app safe to render, and does it build and pass its tests? | unsafe HTML check, `npm run build`, `npm test` | Node 24 |
| `end-to-end` | Does the whole application work when assembled? | see below | Node 24, Docker |
| `security` | Is anything in the repository known to be unsafe? | Trivy file scan | nothing to install |

`RealContentTest` also runs as part of `backend`. It has its own job so a content mistake is easy to spot.

### `end-to-end`, step by step

1. **Write a throwaway `.env`** from `.env.example`, with a random database password.
2. **Check the production settings** without starting anything: demo accounts stay off, cookies stay `Secure`, and only
   Caddy publishes a port, even when the environment variables say otherwise.
3. **Build and start the demo** and wait for every health check.
4. **Run the browser tests** in `frontend/e2e`: playing scenario 001 with a keyboard, accessibility checks, the
   Content Security Policy, and small screens.
5. **Scan the two images**, `pagtuon-api` and `pagtuon-web`.
6. **Show the container logs**, only if something failed.

## Running the checks on your computer

Docker must be running for the backend tests and the end-to-end test. The commands are for PowerShell, and each block
starts at the repository root.

Content only:

```powershell
cd backend; .\mvnw.cmd test "-Dtest=RealContentTest"
```

Backend:

```powershell
cd backend; .\mvnw.cmd verify
```

Frontend (the unsafe HTML check is the `git grep` line, which should print nothing):

```powershell
git grep -nE "dangerouslySetInnerHTML|innerHTML *=|outerHTML *=|insertAdjacentHTML|document\.write|eval\(|new Function" -- frontend/src
```

```powershell
cd frontend; npm ci; npm run build; npm test
```

End to end. First copy `.env.example` to `.env` and set a password, if you have not already:

```powershell
docker compose up --build --wait
```

```powershell
cd frontend; npm ci; npx playwright install chromium; npm run e2e
```

`git grep` only searches files Git tracks, so it misses a new file until you `git add` it. The image and repository
scans need [Trivy](https://trivy.dev) installed:

```powershell
trivy fs --scanners vuln,secret,misconfig --severity HIGH,CRITICAL --ignore-unfixed --exit-code 1 .
```

## When a job fails

| Failing job or step | Where to look |
|---|---|
| `content` | The test output names each broken file and what is wrong with it |
| `backend` | The first failing test in the log |
| `frontend`, unsafe HTML | The log lists the file and line. Render the text as React content instead |
| `frontend`, install | `package.json` and `package-lock.json` disagree. Run `npm install` and commit both |
| `end-to-end`, production settings | A change to `compose.yaml` or `compose.prod.yaml` published a port or made a fixed value configurable |
| `end-to-end`, start or browser tests | The "Show the container logs" step |
| Any Trivy scan | Upgrade the package or base image named in the report to the fixed version it lists |

A scan can start failing without any change of yours, when a new vulnerability is published.

## Changing the workflow

- **Actions are pinned to commit ids**, with the version in a comment. Keep that form when adding one.
  Dependabot proposes updates weekly, for Actions as well as Maven, npm and Docker images.
- **Permissions are read-only.** A job that needs more should ask for it on that job alone.
- **Job ids are the check names** shown on a pull request. If branch protection requires them, renaming a job means
  updating that setting too.
- **No repository secrets are used.** The only password is generated during the run.
