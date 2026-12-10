# Track My Career — Frontend

React 19, TypeScript, Vite, Tailwind CSS v4, Radix UI primitives, and shadcn/ui-style local components. The UI follows the supplied design export in `Track My Career – Dashboard Mockup-project/`.

## Run locally

1. Install Bun and Java 21.
2. Start MySQL and the Spring Boot server in `../Backend` on port `8081`.
3. From this directory run:

   ```sh
   bun install
   bun run dev
   ```

Vite proxies `/api/*` to `http://localhost:8081`. Set `VITE_API_BASE_URL` to override the frontend API base (for example, `https://api.example.com/api/v1`).

## Configure sign-in

In this frontend directory, set these build-time variables in `.env.local` (use the same values in your frontend hosting environment and rebuild):

```dotenv
VITE_SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
VITE_SUPABASE_PUBLISHABLE_KEY=YOUR_SUPABASE_PUBLISHABLE_KEY
```

Use the project's **publishable** key, never a secret or service-role key. `VITE_SUPABASE_ANON_KEY` is also accepted as the public-key variable name. In Supabase Authentication, enable **Email** (with email confirmation) and **Google**. Store Google's OAuth client ID and client secret in the Supabase Google provider settings only. In Google Cloud, use the frontend origin as an authorized JavaScript origin and the **exact callback URL copied from Supabase** as the authorized redirect URI.

In Supabase **URL Configuration**, set the Site URL to the frontend and allow `http://localhost:5173/auth/callback` while developing. Allow the equivalent HTTPS callback on the deployed frontend; configure SPA fallback to `index.html` so callback URLs work on a fresh load. Restart Vite after environment changes. See the [backend setup](../Backend/README.md) for token verification and MySQL ownership.

## Commands

- `bun run dev` — start Vite with hot reload.
- `bun run build` — type-check and create the production build in `dist/`.
- `bun run lint` — run ESLint.
- `bun run preview` — preview the production build locally.

## Connected features

Dashboard metrics, deadlines, and recently updated jobs load from the Jobs API. Jobs support search, filters, pagination, create, view, update, status changes, and permanent delete. Companies support list, create, view, update, delete, and linked-job views. Notes support create, edit, delete, and listing by job, with the Notes page grouping job-specific notes under each company. Interviews and calendar use the interview API. Cover Letters provides a temporary OpenAI chat for job-specific recruiter cold emails; users can refine, edit, and copy drafts, but chat history and drafts are not saved. Candidate profile remains unavailable until its API is implemented.

API contracts are typed in `src/lib/api.ts`. Shared layout and local UI primitives live in `src/components/`; route screens live in `src/pages/`.
