# Submission

Project: **DocSpace – Collaborative Document Editor**

- Live frontend: _paste Vercel URL after deploying_
- Live backend: _paste Render URL after deploying_
- Repository: _paste GitHub URL_
- Walkthrough video: see `VIDEO_URL.txt`

## Feature status

Status means: **Built** = code written and included. **Checked** = I ran it and saw it work. Tick the Checked column yourself as you test.

| Feature | Built | Checked |
|---|---|---|
| Register, login, JWT-protected API | yes | [ ] |
| Create, list, open, update, delete document | yes | [ ] |
| Rename document | yes | [ ] |
| Search documents by title | yes | [ ] |
| Rich text: bold, italic, underline, headings, bullet and numbered lists | yes | [ ] |
| Content stored as Tiptap JSON in MySQL | yes | [ ] |
| Upload `.txt` / `.md` into a new document | yes | [ ] |
| Share by email with VIEW or EDIT | yes | [ ] |
| "Shared with me" list | yes | [ ] |
| Backend blocks edit for VIEW users and access for strangers | yes | [ ] |
| Owner can see and remove people with access | yes | [ ] |
| Automated tests (Mockito unit, MockMvc integration, converter) | yes | [ ] `mvn test` passes |
| Postman collection | yes | [ ] |
| Deployed frontend and backend | no | [ ] |
| 3–5 minute walkthrough video | no | [ ] |

## Not implemented

- `.docx` upload (marked optional in the assignment).
- Real-time collaboration and live cursors. Two editors saving at the same time means last save wins.
- Autosave (there is a Save button, Ctrl/Cmd + S, and an unsaved-changes warning).
- Database migrations (tables are created by Hibernate).
- Password reset, email verification, login rate limiting.

## Known issues to check before submitting

- The AI that generated this code could not compile or run the Java backend in its workspace (Maven Central was blocked there). The code was reviewed by reading only, so run `mvn test` first and fix anything it reports.
- The frontend builds, but it was not clicked through against a running backend.
- TiDB Cloud connection settings (`DB_URL`) must be copied from your own cluster's connect dialog.
- Render's free instance sleeps when idle, so the first request after a break is slow.
