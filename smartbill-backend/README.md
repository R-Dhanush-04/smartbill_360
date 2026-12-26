# SmartBill 360 — Backend

Spring Boot REST API for SmartBill 360.

## Requirements

- JDK 17
- MySQL
- Maven Wrapper (included)

## Local database

The default local profile uses:

- Database: `dhanush`
- Username: `root`
- Password: `root`
- API: `http://localhost:8080`

Create the database before starting the application:

```sql
CREATE DATABASE dhanush;
```

Override the defaults with environment variables when needed: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ORIGINS`, Cashfree sandbox credentials, and mail settings.

## Run locally (Windows PowerShell)

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

The default profile is `local`.

## Production

Activate the `prod` profile and supply all required secrets through the deployment secret store. The production profile uses `ddl-auto=validate`; apply database schema changes through a controlled migration process before deployment. Do not use the local JWT secret or local credentials in production.

## API notes

- Business endpoints derive the active business from the authenticated JWT; do not send a trusted `businessId` from the browser to bypass tenant scoping.
- Platform endpoints under `/api/platform/**` require `SUPER_ADMIN`.
- Cashfree webhooks are received at `/api/webhooks/cashfree`; configure the matching public webhook URL and signing secret in the Cashfree dashboard.
- Frontend return routes: `/payment-result` and `/subscription-result`.
