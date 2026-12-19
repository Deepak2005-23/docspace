# DocSpace – Collaborative Document Editor

A small Google-Docs-style app: sign up, write rich-text documents, upload `.txt` / `.md` files, and share a document with another user as **view-only** or **can edit**. Permissions are enforced on the backend.

| Layer | Technology |
|---|---|
| Frontend | React (Vite), React Router, Tiptap editor |
| Backend | Java 17, Spring Boot 3.5, Spring Security (JWT), Spring Data JPA |
| Database | MySQL (tests use in-memory H2) |
| API testing | Postman collection (`postman_collection.json`) + JUnit / Mockito / MockMvc |

```
docspace/
├── backend/                  Spring Boot REST API
├── frontend/                 React app
├── postman_collection.json   Import into Postman
├── README.md  ARCHITECTURE.md  AI_WORKFLOW.md  SUBMISSION.md
└── VIDEO_URL.txt
```

## 1. Prerequisites

- Java 17 or newer (Java 21 works), Maven 3.9+
- Node.js 20+ and npm
- MySQL 8 (MySQL Workbench is fine)

## 2. Database

```sql
CREATE DATABASE docspace_db;
```

Tables (`users`, `documents`, `document_shares`) are created automatically on the first backend start (`spring.jpa.hibernate.ddl-auto=update`).

## 3. Run the backend

```bash
cd backend
# Defaults: root / root on localhost:3306. Override if yours differ:
export DB_USERNAME=root
export DB_PASSWORD=your_mysql_password
mvn spring-boot:run
```

The API runs on http://localhost:8080. Health check: http://localhost:8080/api/health

### Backend environment variables

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/docspace_db?...` | JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / `root` | Database login |
| `JWT_SECRET` | development value | **Change in production** (32+ characters) |
| `FRONTEND_URL` | `http://localhost:5173` | Allowed CORS origin(s), comma separated |
| `PORT` | `8080` | Server port |

## 4. Run the frontend

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. To point at a different backend, copy `.env.example` to `.env` and set `VITE_API_URL`.

## 5. Try it

1. Register two users (for example Deepak and Ajay; use two browsers or one normal and one private window).
2. As Deepak: **New document**, write something with the toolbar, press **Save** (or Ctrl/Cmd + S).
3. Click **Share**, enter Ajay's email, choose **Can view**.
4. As Ajay: open **Shared with me**. The editor is read-only.
5. As Deepak: share again with **Can edit**. Ajay can now edit and save.
6. **Upload .txt or .md** on the dashboard to create a document from a file.

## 6. Tests

```bash
cd backend
mvn test
```

- `DocumentServiceTest` – Mockito unit tests: create, update, view-only user blocked, stranger blocked, share rules.
- `DocumentApiIntegrationTest` – full API flow with MockMvc and H2: auth, CRUD, sharing, 401/403/404, upload.
- `TextToTiptapConverterTest` – markdown and text upload conversion.

## 7. API summary

All `/api/documents/**` endpoints need `Authorization: Bearer <token>` (get a token from register / login).

| Method | Endpoint | Who can call |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | anyone |
| GET | `/api/auth/me` | logged-in user |
| POST | `/api/documents` | logged-in user |
| GET | `/api/documents?q=` | logged-in user (returns `mine` and `shared`) |
| GET | `/api/documents/{id}` | owner, or anyone it is shared with |
| PUT | `/api/documents/{id}` | owner, or `EDIT` |
| PUT | `/api/documents/{id}/rename` | owner, or `EDIT` |
| DELETE | `/api/documents/{id}` | owner only |
| POST | `/api/documents/{id}/share` | owner only |
| GET | `/api/documents/{id}/shares` | owner only |
| DELETE | `/api/documents/{id}/share/{userId}` | owner only |
| POST | `/api/documents/upload` (multipart `file`) | logged-in user |

Import `postman_collection.json` into Postman. Run **Register** or **Login** first; the token is saved automatically.

## 8. Deployment (free tiers)

Free-tier terms change often. Check each platform's pricing page before you deploy.

**Database – TiDB Cloud Starter (MySQL compatible).** Aiven retired its free MySQL plan, so it is not an option. TiDB Cloud's free Starter plan needs no credit card and speaks the MySQL protocol.
1. Create a Starter cluster, then create a database named `docspace_db` in its SQL editor.
2. Open the cluster's "Connect" dialog and copy host, port, user and password. Use `jdbc:mysql://<host>:4000/docspace_db?sslMode=VERIFY_IDENTITY` as `DB_URL`.

**Backend – Render (Docker).** Render has no native Java runtime, so it builds `backend/Dockerfile`.
1. Push this project to GitHub.
2. Render → New → Web Service → pick the repo, set **Root Directory** to `backend`, **Runtime** to Docker, instance type Free.
3. Add environment variables: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (long random string), `FRONTEND_URL` (set after step 4).
4. Set the health check path to `/api/health`.
5. Free instances sleep when idle, so the first request after a break can be slow.

**Frontend – Vercel.**
1. Vercel → Add New Project → same repo, **Root Directory** `frontend` (Vite is detected automatically).
2. Environment variable: `VITE_API_URL` = your Render URL (no trailing slash).
3. After the first deploy, copy the Vercel URL into `FRONTEND_URL` on Render and redeploy the backend so CORS allows it.
