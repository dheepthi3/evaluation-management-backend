# Internal Evaluation Management System – Backend (FSD-35)

## Project Overview
REST API where evaluators score the submissions assigned to them and admins create and manage assignments and view all evaluations.
**Critical rule: once an evaluation is submitted, its score and remarks are final.** This is enforced in the database layer, not just the UI.

## Tech Stack
Java 17 · Spring Boot 3.2 · Spring Security · Spring Data MongoDB · JWT (jjwt) · MongoDB · Maven

## User Roles & Permissions
| Action | EVALUATOR | ADMIN |
|---|---|---|
| Register / login | ✅ | ✅ |
| View own assigned evaluations | ✅ | – |
| Submit score + remarks (once) | ✅ (own only) | ❌ |
| View all evaluations | ❌ | ✅ |
| Create assignment | ❌ | ✅ |
| Reassign / delete assignment | ❌ | ✅ (only while PENDING) |
| Edit a submitted score | ❌ | ❌ |

## Score Finality
- No endpoint exists to edit a submitted score.
- `POST /api/evaluations/{id}/submit` runs one atomic MongoDB `findAndModify` filtered on `{_id, evaluatorId = caller, status = PENDING}`. A second or concurrent submit matches nothing and returns **409 Conflict**.
- Reassign and delete use the same `status = PENDING` filter, so submitted records are locked for admins too.

## API Endpoints
All endpoints except `/api/auth/*` need `Authorization: Bearer <JWT>`.

| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/api/auth/register` | public | `{name,email,password,role}` → token |
| POST | `/api/auth/login` | public | `{email,password}` → token |
| POST | `/api/evaluations` | ADMIN | Create assignment `{title,description,evaluatorId}` |
| GET | `/api/evaluations` | ADMIN | List all evaluations |
| GET | `/api/evaluators` | ADMIN | List evaluator users |
| PUT | `/api/evaluations/{id}/assignment` | ADMIN | Reassign `{evaluatorId}` (PENDING only) |
| DELETE | `/api/evaluations/{id}` | ADMIN | Delete (PENDING only) |
| GET | `/api/evaluations/my` | EVALUATOR | My assigned evaluations |
| POST | `/api/evaluations/{id}/submit` | EVALUATOR | `{score 0-100, remarks}`; final, 409 if already submitted |
| GET | `/api/evaluations/{id}` | ADMIN / owner | Evaluation details |

Status codes: 401 no/invalid token · 403 wrong role · 404 not found or not yours · 409 already final · 400 validation error.

## Database Schema (MongoDB)
**users**: `_id`, `name`, `email` (unique index), `password` (BCrypt hash), `role` (`EVALUATOR` | `ADMIN`)

**evaluations**: `_id`, `title`, `description`, `evaluatorId` (→ users._id), `score` (null until submitted), `remarks`, `status` (`PENDING` | `SUBMITTED`), `createdAt`, `submittedAt`

## Environment Variables
| Name | Purpose |
|---|---|
| `MONGODB_URI` | MongoDB connection string (default `mongodb://localhost:27017/evaluation_db`) |
| `JWT_SECRET` | JWT signing secret, **at least 32 characters** (required) |
| `JWT_EXPIRATION_MS` | Token lifetime (default 86400000) |
| `CORS_ORIGINS` | Comma-separated allowed origins |
| `PORT` | Server port (default 8080) |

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
# 1. register one admin and one evaluator
curl -s -X POST $B/auth/register -H 'Content-Type: application/json' -d '{"name":"Admin","email":"admin@x.com","password":"secret1","role":"ADMIN"}'
curl -s -X POST $B/auth/register -H 'Content-Type: application/json' -d '{"name":"Eva","email":"eva@x.com","password":"secret1","role":"EVALUATOR"}'
# copy each "token" and the evaluator "id" from the responses
# 2. admin creates an assignment
curl -s -X POST $B/evaluations -H "Authorization: Bearer $ADMIN_TOKEN" -H 'Content-Type: application/json' -d '{"title":"Project A","description":"Review","evaluatorId":"'$EVAL_ID'"}'
# 3. evaluator submits (works once)
curl -s -X POST $B/evaluations/$EVAL_DOC_ID/submit -H "Authorization: Bearer $EVAL_TOKEN" -H 'Content-Type: application/json' -d '{"score":85,"remarks":"Good"}'
# 4. submit again -> 409 Conflict (score is final)
```

## Deployment
Deploy with the included `Dockerfile` (Render/Railway) and MongoDB Atlas. Set `MONGODB_URI`, `JWT_SECRET` and `CORS_ORIGINS` as environment variables.

## Live Links
- Backend: _add link_
