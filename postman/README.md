# SkillBridge Postman API

## Import and run

1. Import `SkillBridge.postman_collection.json` and `SkillBridge.local.postman_environment.json` into Postman.
2. Select the `SkillBridge Local` environment.
3. Set `username` to a new username and `password` to a password for your local demo account. Do not reuse a production password.
4. Start the backend and MySQL, then run **Authentication → Register**, followed by **Authentication → Login (captures JWT)**. Login stores the actual API token in `jwtToken`.
5. Run the protected request folders. Create requests save actual response IDs into the environment for subsequent get/update/delete requests.

The environment targets `http://localhost:8081`, matching `start-skillbridge.cmd`. Change `baseUrl` if the backend uses another port.

## Authentication

`POST /register` and `POST /login` are public. Every `/api/**` route below requires `Authorization: Bearer {{jwtToken}}`, except the two requests in the security folder that deliberately test missing and invalid tokens. Private records are scoped to the username in the verified JWT.

## Routes covered

- Auth: `POST /register`, `POST /login` (captures the returned JWT).
- Internships: `GET/POST /api/internships`, `GET/PUT/DELETE /api/internships/{id}`.
- Skills: `GET/POST /api/skills`, `GET/PUT/DELETE /api/skills/{id}`, `GET/POST /api/skills/{id}/progress`.
- Skill gap: `GET /api/skill-gaps/roles`, `GET /api/skill-gaps?role=Web%20Developer`.
- Goals: `GET/POST /api/goals`, `GET/PUT/DELETE /api/goals/{id}`; milestone list/create at `/api/goals/{id}/milestones` and update/delete at `/api/goals/{goalId}/milestones/{milestoneId}`.
- Portfolio: project CRUD at `/api/projects` and `/api/projects/{id}`; certificate/achievement CRUD at `/api/achievements` and `/api/achievements/{id}`.
- Validation/security: missing token `401`, invalid token `401`, negative skill hours `400`, missing or foreign-owned skill `404`.

The role requirements are fixed, documented backend rules; they are not generated from AI or external job-market feeds. Request tests assert actual response status and data. Create requests write to the configured MySQL database; delete requests remove only the IDs saved by this environment. Use a disposable demo account and records for faculty walkthroughs.
