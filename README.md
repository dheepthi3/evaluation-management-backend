# Internal Evaluation Management System – Backend (FSD-35)

## Project Overview
REST API where **admins** create submissions and assign them to evaluators, and **evaluators** score the submissions assigned to them.
**Critical rule: once an evaluation is submitted, its score and remarks are final.** This is enforced in the database layer and the API, not just the UI.

## Tech Stack
Java 17 · Spring Boot 3.2 · Spring Security · Spring Data MongoDB · JWT (jjwt) · MongoDB · Maven · Docker

## User Roles & Permissions
| Action | EVALUATOR | ADMIN |
|---|---|---|
| Register / login | ✅ | ✅ |
| View own assignments (with submission details) | ✅ | – |
| Submit score + remarks (once, own assignments only) | ✅ | ❌ |
| View own evaluations | ✅ | – |
| View all evaluations / evaluation details | ❌ | ✅ |
| Create submissions, view submissions | ❌ | ✅ |
| Create / reassign / delete assignments | ❌ | ✅ (only while `ASSIGNED`) |
| Edit or delete a submitted evaluation | ❌ | ❌ |

## Score Finality (how it is enforced)
1. **No update/delete endpoint exists** for evaluations.
2. `POST /api/evaluations` first runs one atomic MongoDB `findAndModify` on the assignment, filtered on `{_id, evaluatorId = caller, status = ASSIGNED}` and setting `status = COMPLETED`. Only one request can ever win; a second or concurrent submit matches nothing and gets **409 Conflict**.
3. A **unique index on `evaluations.assignmentId`** is a second database-level guard against duplicates.
4. Reassign and delete use the same `status = ASSIGNED` filter, so completed assignments are locked for admins too.
5. Works on a standalone MongoDB; no replica set or transactions needed.

## API Endpoints
All endpoints except `/api/auth/*` and `/health` need `Authorization: Bearer <JWT>`.

### Auth (public)
| Method | Path | Body | Notes |
|---|---|---|---|
| POST | `/api/auth/register` | `{name, email, password(min 6), role?, adminKey?}` | `role` = `EVALUATOR` (default) or `ADMIN`. Returns `{token,id,name,email,role}` |
| POST | `/api/auth/login` | `{email, password}` | Returns `{token,id,name,email,role}` |

### Admin (`ROLE_ADMIN`)
| Method | Path | Description |
|---|---|---|
| GET | `/api/admin/evaluators` | List evaluator users (for the assign dropdown) |
| POST | `/api/admin/submissions` | `{title, description?, candidateName}` |
| GET | `/api/admin/submissions` | List submissions |
| GET | `/api/admin/submissions/{id}` | One submission |
| POST | `/api/admin/assignments` | `{submissionId, evaluatorId}` → 201 (409 if that pair already exists) |
| GET | `/api/admin/assignments` | List all assignments (with names and status) |
| PUT | `/api/admin/assignments/{id}` | Reassign `{evaluatorId}` (409 if `COMPLETED`) |
| DELETE | `/api/admin/assignments/{id}` | Delete (409 if `COMPLETED`) → 204 |
| GET | `/api/admin/evaluations` | List all submitted evaluations |
| GET | `/api/admin/evaluations/{id}` | One evaluation |

### Evaluator (`ROLE_EVALUATOR`)
| Method | Path | Description |
|---|---|---|
| GET | `/api/assignments/mine` | My assignments incl. submission title/description/candidate |
| GET | `/api/assignments/{id}` | One of my assignments (404 if not mine) |
| POST | `/api/evaluations` | `{assignmentId, score(>=0), maxScore?(default 100), remarks}` → 201; **final**, 409 if already submitted |
| GET | `/api/evaluations/mine` | My submitted evaluations |
| GET | `/api/evaluations/{id}` | Admin: any. Evaluator: own only (404 otherwise) |

### Public
`GET /health` → `{"status":"UP"}`

**Status codes:** 400 validation error (or score > maxScore) · 401 missing/invalid token or bad login · 403 wrong role · 404 not found or not yours · 409 already final / duplicate.
Error body: `{"message": "..."}`

## Database Schema (MongoDB)
**users**: `_id`, `name`, `email` (unique index, lower-cased), `password` (BCrypt hash), `role` (`EVALUATOR` | `ADMIN`), `createdAt`

**submissions**: `_id`, `title`, `description`, `candidateName`, `createdBy` (→ users._id), `createdAt`

**assignments**: `_id`, `submissionId` (→ submissions._id), `evaluatorId` (→ users._id, indexed), `assignedBy`, `status` (`ASSIGNED` | `COMPLETED`), `assignedAt`, `completedAt`; unique compound index `(submissionId, evaluatorId)`

**evaluations**: `_id`, `assignmentId` (**unique index**), `submissionId`, `evaluatorId`, `score`, `maxScore`, `remarks`, `status` (`SUBMITTED`), `submittedAt`

## Environment Variables
| Name | Purpose |
|---|---|
| `MONGODB_URI` | MongoDB connection string (default `mongodb://localhost:27017/evaluation_db`) |
| `JWT_SECRET` | JWT signing secret, **at least 32 characters** (required; app refuses to start otherwise) |
| `JWT_EXPIRATION_MS` | Token lifetime (default 86400000) |
| `CORS_ORIGINS` | Comma-separated allowed origins (default `http://localhost:5173`) |
| `PORT` | Server port (default 8080) |
| `ADMIN_REGISTRATION_KEY` | Optional. If set, registering as ADMIN requires `adminKey` with this value. Recommended in production |

## Run Locally
Prerequisites: JDK 17+, Maven, MongoDB running locally (or an Atlas URI).
```bash
export MONGODB_URI=mongodb://localhost:27017/evaluation_db
export JWT_SECRET=change-this-to-a-long-random-string-at-least-32-chars
mvn spring-boot:run        # http://localhost:8080
```
(PowerShell: `$env:JWT_SECRET="..."`)

## Quick Test with curl
```bash
B=http://localhost:8080/api
J='Content-Type: application/json'

# 1. register an admin and an evaluator (copy the tokens and the evaluator id)
curl -s -X POST $B/auth/register -H "$J" -d '{"name":"Admin","email":"admin@x.com","password":"secret1","role":"ADMIN"}'
curl -s -X POST $B/auth/register -H "$J" -d '{"name":"Eva","email":"eva@x.com","password":"secret1","role":"EVALUATOR"}'

# 2. admin creates a submission, then assigns it to the evaluator
curl -s -X POST $B/admin/submissions -H "Authorization: Bearer $ADMIN_TOKEN" -H "$J" -d '{"title":"Project A","description":"Review","candidateName":"Ravi"}'
curl -s -X POST $B/admin/assignments -H "Authorization: Bearer $ADMIN_TOKEN" -H "$J" -d '{"submissionId":"'$SUB_ID'","evaluatorId":"'$EVAL_ID'"}'

# 3. evaluator lists assignments and submits once
curl -s $B/assignments/mine -H "Authorization: Bearer $EVAL_TOKEN"
curl -s -X POST $B/evaluations -H "Authorization: Bearer $EVAL_TOKEN" -H "$J" -d '{"assignmentId":"'$ASSIGN_ID'","score":85,"maxScore":100,"remarks":"Good"}'

# 4. submit again -> 409 Conflict (score is final)
curl -s -o /dev/null -w "%{http_code}\n" -X POST $B/evaluations -H "Authorization: Bearer $EVAL_TOKEN" -H "$J" -d '{"assignmentId":"'$ASSIGN_ID'","score":10,"remarks":"changed"}'

# 5. admin views all evaluations
curl -s $B/admin/evaluations -H "Authorization: Bearer $ADMIN_TOKEN"
```

## Deployment
Deploy with the included `Dockerfile` (Render/Railway) and MongoDB Atlas. Set `MONGODB_URI`, `JWT_SECRET`, `CORS_ORIGINS` (your frontend URL) and optionally `ADMIN_REGISTRATION_KEY`. Use `/health` as the health-check path.

## Live Links
- Backend: _add link_
- Frontend: _add link_
