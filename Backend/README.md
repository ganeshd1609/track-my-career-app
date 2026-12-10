# Deploy the backend on Render

Create a Render **Web Service** from this repository using the **Docker** runtime. Set **Root Directory** to `Backend`, **Dockerfile Path** to `./Dockerfile`, and **Docker Build Context Directory** to `.` (both paths are relative to the root directory). Leave the Docker command override empty. Use `/api/v1/hello` as the health check path.

Configure these environment variables on the service before deploying:

- `DB_URL`: JDBC URL for a reachable MySQL database, e.g. `jdbc:mysql://HOST:3306/track_my_career`. Use the TLS settings required by your database provider. The database must already exist and the database user needs permission to run the Flyway migrations.
- `DB_USERNAME` and `DB_PASSWORD`: the database user's credentials. These variables are also required when running locally. Do not commit their values.
- `OPENAI_API_KEY`: optional, for listing autofill and cold-email generation only. Use a new key if a previous key was exposed. `OPENAI_MODEL` optionally overrides the model.

Render supplies `PORT`; Spring Boot listens on it automatically. The container defaults to port `10000`; running outside Docker still defaults to `8081`. MySQL is not bundled with the backend: `localhost` inside the container refers to the container itself.

**Access control:** The API currently has no authentication. Restrict access before deploying real application data or enabling a billable AI key on an internet-facing service.
