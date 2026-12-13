# Deploy the backend on Render

Create a Render **Web Service** from this repository using the **Docker** runtime. Set **Root Directory** to `Backend`, **Dockerfile Path** to `./Dockerfile`, and **Docker Build Context Directory** to `.` (both paths are relative to the root directory). Leave the Docker command override empty. Use `/api/v1/hello` as the health check path.

Configure these environment variables on the service before deploying:

- `DB_URL`: JDBC URL for a reachable MySQL database, e.g. `jdbc:mysql://HOST:3306/track_my_career`. Use the TLS settings required by your database provider. The database must already exist and the database user needs permission to run the Flyway migrations.
- `DB_USERNAME` and `DB_PASSWORD`: the database user's credentials. These variables are also required when running locally. Do not commit their values.
- `OPENAI_API_KEY`: optional, for listing autofill and cold-email generation only. Use a new key if a previous key was exposed. `OPENAI_MODEL` optionally overrides the model.

Render supplies `PORT`; Spring Boot listens on it automatically. The container defaults to port `10000`; running outside Docker still defaults to `8081`. MySQL is not bundled with the backend: `localhost` inside the container refers to the container itself.

## Supabase accounts and private workspaces

- Set **`SUPABASE_URL`** to the project URL (e.g. `https://YOUR_PROJECT_REF.supabase.co`). The backend uses its `/auth/v1` issuer and public JWKS endpoint to verify access tokens. Use an active **asymmetric JWT signing key** (ES256 or RS256) in Supabase; legacy HS256 tokens are not accepted. Never supply a service-role key, OAuth client secret, or JWT signing secret to the frontend. Restart after setting environment variables.
- Set **`FRONTEND_ORIGIN`** to the exact frontend origin, without a path or trailing slash (default `http://localhost:5173`). This controls browser CORS; authorization is enforced independently for every API client.
- Only `GET /api/v1/hello` is public. For Postman or other clients, use a signed-in user's **Supabase access token** as a Bearer token. A missing or invalid token returns `401`. Requests for another user's record return `404` without revealing its existence. MySQL remains the application database; isolation does not rely on Supabase database RLS.
- **Existing installations:** back up MySQL first. The ownership migration leaves old records unassigned and inaccessible; there is no automatic first-user claim. All accounts start empty. Do not run the old unauthenticated backend against the migrated database alongside the new one. Disable the old public service before switching traffic.

Run backend tests against a **disposable MySQL database**. Tests use a local test issuer for signed JWT checks and do not require a real Supabase login or keys. Before going live, sign in with two real test accounts (one Google, one email/password), create a job as A, verify B's jobs/search/notes/calendar are empty, and verify B cannot access A's job by URL. Sign out and confirm protected pages no longer show either account's data. Configure email delivery and appropriate rate limits before opening registration publicly.
