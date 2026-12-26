# SmartBill 360 — Frontend

React + Vite frontend for the SmartBill 360 billing and business-management platform.

## Requirements

- Node.js 22 LTS (Vite 8 requires a modern Node.js release)
- npm
- SmartBill 360 backend running at `http://localhost:8080`

## Local setup

1. Open this folder in a terminal.
2. Copy `.env.example` to `.env`.
3. Install the exact locked dependencies:

   ```bash
   npm ci
   ```

4. Start the development server:

   ```bash
   npm run dev
   ```

5. Open `http://localhost:5173`.

## Validation

```bash
npm run lint
npm run build
```

The lint command is clean in the reviewed source. The build must be run after `npm ci` on the target OS so Vite/Rolldown installs its matching native optional package.

## Environment

- `VITE_API_BASE_URL`: backend origin, without `/api`
- `VITE_CASHFREE_MODE`: `sandbox` for local testing; use `production` only with production Cashfree credentials and backend configuration.

Never commit `.env` or production credentials. `.env.example` contains safe local defaults.
