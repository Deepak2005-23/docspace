# AI Workflow

> Edit this file so it describes what **you** actually did. Reviewers read it to see how you used AI and how you checked its work. Keep the facts below only if they are true for you.

## Tools used

- **Claude (Anthropic)** generated the first version of the project: Spring Boot backend, React and Tiptap frontend, tests, Dockerfile, Postman collection and these documents.
- ChatGPT / Codex: _write here if you also used them, and for what._

## How the work was split

| Part | Done by AI | Done / to be done by me |
|---|---|---|
| Project structure and database design | Proposed from the assignment steps | Read and understood each table and relationship |
| Backend (entities, services, controllers, security) | Generated | Run it, step through one request in a debugger |
| Permission rules | Generated, listed in `ARCHITECTURE.md` | Confirm they match the assignment (VIEW cannot edit, EDIT can) |
| React UI and Tiptap editor | Generated | Run it, try all flows in two browsers |
| Tests | Generated | Run `mvn test`, read each test and what it protects |
| Deployment | Instructions only | Create the accounts and deploy |
| Walkthrough video | – | Record it myself |

## What was verified, and how

| Check | Result |
|---|---|
| Frontend production build (`npm run build`) | Passed in the AI's workspace |
| Markdown/text converter (`TextToTiptapConverter`) compiled alone and run on sample input | Output matched what `TextToTiptapConverterTest` expects |
| Backend compile and `mvn test` | **Not run by the AI.** Its workspace could not reach Maven Central. Run it locally and record the result here. |
| Backend run against MySQL | Not done by the AI |
| Manual test in browser (share VIEW then EDIT) | Not done by the AI |
| Postman: all 12 requests | Not done by the AI |

My results (fill in):

- `mvn test`: ______ tests, ______ failures
- Manual test of VIEW and EDIT sharing: ______
- Postman run: ______

## Decisions I reviewed or changed

Examples of things worth noting, if they apply to you:

- JWT login was added even though the brief only listed a users table, because sharing needs to know who is logged in.
- Repository queries were split into "with search" and "without search" versions to avoid null-parameter problems in JPQL.
- Tiptap v2 was pinned so that `@tiptap/extension-underline` matches the assignment (Tiptap v3 bundles underline in StarterKit).

_Add bugs you found and fixed, with what the AI got wrong and how you noticed._

## Prompts that worked

_Paste two or three of your own prompts and what they produced._

## What I can explain in the interview

- How a request travels: React → `api.js` → JWT filter → controller → service → repository → MySQL.
- Why permission checks live in `DocumentService` and not only in the UI.
- Why content is stored as Tiptap JSON.
- What is missing: real-time collaboration, autosave, migrations.
