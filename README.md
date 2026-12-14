# Hospital Appointment Booking API

A Java 17 and Spring Boot REST API for patient registration, doctor discovery, appointment scheduling, and clinic administration. It uses JWT bearer authentication, role-based authorization, MySQL, Flyway schema migrations, and DTO-based API contracts.

## Features

- Patient registration and login with BCrypt password hashing and expiring JWT access tokens.
- Roles for `PATIENT`, `DOCTOR`, and `ADMIN`; self-service registration is restricted to patients.
- Public doctor and specialization directory, with specialization filtering and open-slot lookup.
- Doctor-managed availability windows. Overlapping availability for the same doctor is rejected.
- Patient booking, appointment history, cancellation, and doctor decisions.
- Transactional booking with a pessimistic lock on the doctor record and overlap checks to serialize concurrent bookings.
- Admin management for doctors, patients, specializations, and appointment status.
- Patient profile editing, Doctor experience details, live Admin statistics, and searchable/sortable doctor listings.
- Appointment availability suggestions, Patient waitlists with release notifications, verified-visit reviews, and reschedule history.
- Private medical-report uploads/downloads for Patients and their treating Doctors; Patients can print prescriptions and schedule daily in-app medication reminders.
- Patient-only AI symptom guidance through an OpenAI-compatible API, and private Jitsi rooms for confirmed appointments.
- Razorpay test-mode appointment checkout with server-side signature and captured-payment verification.
- Consistent validation/error responses, OpenAPI/Swagger documentation, health endpoint, and tests.
- Flyway-owned MySQL schema; Hibernate validates the schema at startup rather than changing production tables automatically.

## Technology

Java 17, Spring Boot 3.3, Spring MVC, Spring Security, Spring Data JPA/Hibernate, MySQL 8+, Flyway, JJWT, Springdoc OpenAPI, Lombok, Jakarta Bean Validation, JUnit 5, Mockito, MockMvc, and H2 for integration tests.

## Architecture

```text
com.hospital.booking
├── config/        Security, OpenAPI, and opt-in admin bootstrap
├── controller/    REST endpoints
├── domain/        Roles and appointment states
├── dto/           Validated request and response models
├── entity/        JPA entities and relationships
├── exception/     API exceptions and global error response
├── repository/    Spring Data JPA repositories
├── security/      JWT filter, token service, and user details
└── service/       Business rules and transactional workflows
```

Controllers accept/return DTOs; services own business rules and transactions; repositories own persistence. A doctor and their user account share an ID. Each availability row represents a bookable interval. An active appointment is `PENDING` or `CONFIRMED`; the database foreign keys and unique availability window complement the service-level locking and conflict checks.

## Requirements

- JDK 17+
- Maven 3.8+
- MySQL 8+

## Configuration and installation

1. Create a MySQL database and application user. Grant that user access only to the application database.
2. Set the environment variables below. `JWT_SECRET` must be Base64 encoding of at least 32 cryptographically random bytes; it is not a plain-text password.
3. Run the application. Flyway applies the versioned schema and data migrations in `src/main/resources/db/migration/`; migrations add the medical departments, appointment history, notifications, reports, reminders, and video-room metadata without replacing existing appointments. Hibernate checks that the schema matches the entities.

PowerShell example (replace the database values with your own):

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/hospital_booking?serverTimezone=UTC"
$env:DB_USERNAME = "your_database_user"
$env:DB_PASSWORD = "your_database_password"
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
mvn spring-boot:run
```

Alternatively, copy `.env.example` into your environment manager and replace every `REPLACE_*` value. The application does not load `.env` files itself.

| Variable | Required | Description |
|---|---:|---|
| `DB_URL` | Yes | JDBC URL for MySQL |
| `DB_USERNAME` | Yes | MySQL application user |
| `DB_PASSWORD` | Yes | MySQL application password |
| `JWT_SECRET` | Yes | Base64-encoded random key; minimum 256 bits |
| `JWT_EXPIRATION_MS` | No | Token lifetime in milliseconds (default `3600000`) |
| `SERVER_PORT` | No | HTTP port (default `8080`) |
| `APP_BOOTSTRAP_ADMIN_EMAIL` | No | Optional initial administrator email |
| `APP_BOOTSTRAP_ADMIN_PASSWORD` | No | Optional initial administrator password; at least 12 characters |
| `AI_API_KEY` | No | Key for the configured OpenAI-compatible Chat Completions API; symptom checker responds unavailable if unset |
| `AI_BASE_URL` | No | OpenAI-compatible API base URL (default `https://api.groq.com/openai/v1`) |
| `AI_MODEL` | No | Chat model name (default `llama-3.1-8b-instant`) |
| `AI_CONNECT_TIMEOUT_MS` | No | AI connection timeout (default `5000`) |
| `AI_READ_TIMEOUT_MS` | No | AI response timeout (default `20000`) |
| `JITSI_BASE_URL` | No | Jitsi host (default `https://meet.jit.si`) |
| `MEDICAL_REPORTS_DIRECTORY` | No | Private report storage directory (default `./secure-uploads`); use persistent storage outside the static web root |
| `MEDICATION_REMINDER_SCAN_DELAY_MS` | No | Reminder scan interval in milliseconds (default `60000`) |
| `RAZORPAY_TEST_KEY_ID` | No | Razorpay test key ID; must start with `rzp_test_` |
| `RAZORPAY_TEST_KEY_SECRET` | No | Razorpay test key secret; never sent to the browser |
| `APPOINTMENT_AMOUNT_PAISE` | No | Required positive appointment amount in paise before payment can be enabled; currency is INR |
| `RAZORPAY_CONNECT_TIMEOUT_MS` | No | Razorpay connection timeout (default `5000`) |
| `RAZORPAY_READ_TIMEOUT_MS` | No | Razorpay response timeout (default `20000`) |
| `EMAIL_NOTIFICATIONS_ENABLED` | No | Enable post-commit SMTP email notifications (default `false`) |
| `EMAIL_FROM` | When email is enabled | Verified sender address |
| `SMTP_HOST` | When email is enabled | SMTP server hostname |
| `SMTP_PORT` | No | SMTP server port (default `587`) |
| `SMTP_USERNAME` / `SMTP_PASSWORD` | When required by SMTP | SMTP authentication credentials |
| `SMTP_AUTH` / `SMTP_STARTTLS` | No | SMTP authentication and STARTTLS toggles |
| `SMTP_CONNECT_TIMEOUT_MS` / `SMTP_READ_TIMEOUT_MS` / `SMTP_WRITE_TIMEOUT_MS` | No | SMTP timeouts in milliseconds |
| `SMS_NOTIFICATIONS_ENABLED` | No | Enable post-commit SMS notifications (default `false`) |
| `SMS_API_URL` / `SMS_API_TOKEN` / `SMS_SENDER_ID` | When SMS is enabled | HTTPS endpoint and bearer-authenticated generic JSON SMS adapter configuration |
| `SMS_CONNECT_TIMEOUT_MS` / `SMS_READ_TIMEOUT_MS` | No | SMS request timeouts in milliseconds |

### Initial administrator

There is deliberately no public administrator registration endpoint. For a first local/deployment bootstrap, set both `APP_BOOTSTRAP_ADMIN_EMAIL` and `APP_BOOTSTRAP_ADMIN_PASSWORD` before starting the service. The startup runner creates the account only if that email is unused; it never replaces an existing password. Remove the bootstrap variables after the initial account exists. If only one value is provided, startup fails explicitly.

## Run and test

```powershell
mvn test
mvn spring-boot:run
```

The integration tests use an isolated in-memory H2 database. Production configuration uses MySQL. Do not use `ddl-auto=create` or a test database in production.

## API documentation

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health: `http://localhost:8080/actuator/health`

Authorize in Swagger UI with the login response token; enter the JWT as a Bearer token.

## API endpoints

All routes are prefixed with `/api/v1`. Protected routes require `Authorization: Bearer <JWT>`.

| Method | Route | Access | Purpose |
|---|---|---|---|
| `POST` | `/auth/register` | Public | Register a patient |
| `POST` | `/auth/login` | Public | Authenticate any account |
| `GET` | `/doctors` | Public | List active doctors; optional `?specialization=Cardiology` |
| `GET` | `/doctors/{doctorId}` | Public | Doctor profile |
| `GET` | `/doctors/{doctorId}/availability?date=YYYY-MM-DD` | Public | Open appointment intervals |
| `GET` | `/specializations` | Public | List specializations |
| `GET` | `/patients/me` | Patient | Own profile |
| `GET` | `/patients/me/appointments` | Patient | Appointment history |
| `GET` | `/patients/me/medical-records` | Patient | Own consultation records |
| `GET` | `/patients/me/prescriptions` | Patient | Own prescriptions |
| `PATCH` | `/patients/me` | Patient | Update own profile details |
| `GET/POST/DELETE` | `/patients/me/waitlist[/{id}]` | Patient | Manage own appointment waitlist entries |
| `GET` | `/patients/me/reviews` | Patient | Own submitted Doctor reviews |
| `POST` | `/appointments/{id}/review` | Patient | Review own completed appointment |
| `GET/POST` | `/patients/me/reports` | Patient | List or upload own PDF/PNG/JPEG medical reports (10 MB maximum) |
| `GET` | `/patients/me/reports/{id}/file` | Patient | Download own private report |
| `GET` | `/patients/me/medication-reminders` | Patient | List own daily medication reminders |
| `POST` | `/patients/me/medication-reminders/prescriptions/{id}` | Patient | Schedule an in-app daily reminder for own prescription |
| `DELETE` | `/patients/me/medication-reminders/{id}` | Patient | Remove own reminder |
| `POST` | `/ai/symptom-check` | Patient | Request non-diagnostic general guidance from configured AI provider |
| `POST` | `/appointments/{id}/payment/order` | Patient | Create/retrieve a Razorpay test-mode order for own appointment |
| `POST` | `/appointments/{id}/payment/verify` | Patient | Verify the Razorpay signature and captured payment for own appointment |
| `POST` | `/appointments` | Patient | Book an availability interval |
| `PATCH` | `/appointments/{id}/cancel` | Patient | Cancel own appointment |
| `PUT` | `/appointments/{id}/reschedule` | Patient | Reschedule to another open slot with the same doctor |
| `GET` | `/appointments/{id}/reschedule-history` | Patient | View the patient's rescheduling history |
| `GET` | `/appointments/doctor` | Doctor | Assigned appointments and patient details |
| `PATCH` | `/appointments/{id}/decision?status=CONFIRMED` | Doctor | Confirm, reject, or complete an assigned appointment |
| `POST` | `/doctor/appointments/{appointmentId}/medical-record` | Doctor | Add a clinical record to an assigned confirmed/completed appointment |
| `GET` | `/doctor/patients/{patientId}/medical-records` | Doctor | Read records for a patient with whom the doctor has an appointment |
| `GET` | `/doctor/patients/{patientId}/reports` | Doctor | List reports for a patient with whom the Doctor has an appointment |
| `GET` | `/doctor/reports/{id}/file` | Doctor | Download a report for a patient with whom the Doctor has an appointment |
| `POST` | `/doctor/medical-records/{recordId}/prescriptions` | Doctor | Add a prescription to the doctor's medical record |
| `POST` | `/doctor/availability` | Doctor | Add an availability interval |
| `DELETE` | `/doctor/availability/{id}` | Doctor | Delete an interval without appointment history |
| `POST` | `/appointments/{id}/video-call` | Patient/Doctor | Create or retrieve the same private Jitsi room for a confirmed appointment |
| `GET/POST/PUT/DELETE` | `/admin/doctors[/{id}]` | Admin | List, add, update, and deactivate doctor accounts |
| `GET/DELETE` | `/admin/patients[/{id}]` | Admin | List and deactivate patient accounts |
| `POST/PUT/DELETE` | `/admin/specializations[/{id}]` | Admin | Manage specializations |
| `GET` | `/admin/appointments` | Admin | List appointments |
| `PATCH` | `/admin/appointments/{id}` | Admin | Apply a valid appointment status transition |

Deleting doctor or patient accounts is a soft deactivation so appointment history and audit context remain intact. Patients can cancel only pending/confirmed appointments at least 24 hours before the slot. Doctors confirm or reject pending appointments and can complete confirmed appointments only after the scheduled end. Doctors may attach one clinical record to each confirmed or completed appointment. Admin actions use the same valid lifecycle transitions.

## Example requests

Register:

```http
POST /api/v1/auth/register
Content-Type: application/json

{
  "firstName": "Taylor",
  "lastName": "Patient",
  "email": "taylor@example.com",
  "password": "replace-with-a-long-password",
  "dateOfBirth": "1990-04-15",
  "phoneNumber": "+1-555-0100"
}
```

Login:

```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "email": "taylor@example.com",
  "password": "replace-with-a-long-password"
}
```

Example response:

```json
{
  "accessToken": "<signed-JWT>",
  "tokenType": "Bearer",
  "expiresInSeconds": 3600,
  "user": {
    "id": 42,
    "firstName": "Taylor",
    "lastName": "Patient",
    "email": "taylor@example.com",
    "role": "PATIENT"
  }
}
```

Book a listed availability `id`:

```http
POST /api/v1/appointments
Authorization: Bearer <signed-JWT>
Content-Type: application/json

{
  "availabilityId": 123,
  "reason": "Annual checkup"
}
```

Create an appointment-linked clinical record as its assigned doctor:

```http
POST /api/v1/doctor/appointments/123/medical-record
Authorization: Bearer <doctor-JWT>
Content-Type: application/json

{
  "diagnosis": "Seasonal allergic rhinitis",
  "consultationNotes": "Symptoms discussed and examination completed.",
  "treatmentPlan": "Supportive care and trigger avoidance.",
  "followUpRecommendations": "Follow up if symptoms persist."
}
```

The patient can then retrieve their own records and prescriptions from `/api/v1/patients/me/medical-records` and `/api/v1/patients/me/prescriptions`. A doctor can create a prescription under `/api/v1/doctor/medical-records/{recordId}/prescriptions`; the patient receives an in-app notification. Clinical records are restricted to the assigned doctor and the patient account linked to the appointment.

Medical reports are stored outside the static web root under `MEDICAL_REPORTS_DIRECTORY`; the API checks PDF, PNG, and JPEG file signatures and authorizes downloads for the owner or a Doctor who has an appointment with that Patient. Medication reminders use the server's local clock and create one in-app notification per reminder per day; Patients choose the time and date range. Confirmed appointments can get a Jitsi room through the protected video-call endpoint.

The symptom checker sends only the entered symptom text and the active specialty names to `AI_BASE_URL`; it does not persist the symptom text. The UI warns Patients not to include identifying details. AI output is general information, never a diagnosis or treatment plan; urgent concerns should go to local emergency services. The endpoint remains unavailable until `AI_API_KEY` is configured, and the provider must support OpenAI-compatible Chat Completions with JSON response format.

Razorpay payment is disabled until both test credentials and `APPOINTMENT_AMOUNT_PAISE` are configured. The backend rejects non-test key IDs, verifies the checkout HMAC, then checks the payment with Razorpay and marks it paid only when the provider reports a captured payment with the matching amount and currency. No live-mode credentials are accepted.

Email and SMS notification delivery are opt-in. Email uses standard SMTP; SMS uses a provider-neutral HTTPS adapter that posts `to`, `senderId`, and `message` as JSON with a bearer token. Delivery runs after the in-app notification transaction commits; delivery errors are logged without losing the in-app notification. Configure the SMS endpoint to accept that JSON contract.

Validation errors and application errors use this response shape:

```json
{
  "timestamp": "2026-11-02T10:00:00Z",
  "status": 409,
  "error": "Conflict",
  "message": "The doctor already has an appointment at this time",
  "path": "/api/v1/appointments",
  "details": []
}
```

## Screenshots

Screenshots of the public homepage, doctor directory, and role-based dashboards can be added here.

## React frontend

The separate [`frontend/`](./frontend/) application is a Vite + React single-page app connected to the existing `/api/v1` Spring endpoints. It uses the actual backend DTOs and JWT bearer token, and does not add or require replacement API routes.

### Start both applications

1. Configure MySQL and the backend environment variables above, including a strong Base64 `JWT_SECRET`. For a first administrator, set both bootstrap admin variables before the backend's first start.
   The frontend requires Node.js 20.19+ (or 22.12+) and npm.
2. From the project root, start Spring Boot:

   ```powershell
   mvn spring-boot:run
   ```

3. In a second terminal:

   ```powershell
   Set-Location .\frontend
   Copy-Item .env.example .env.local
   # Edit .env.local if the backend is not listening at http://localhost:8080.
   npm install
   npm run dev
   ```

4. Open `http://localhost:5173`. Vite proxies `/api` and `/actuator` to `VITE_BACKEND_URL`, which defaults to `http://localhost:8080`. Override that value in `frontend/.env.local` if needed. The frontend calls `VITE_API_BASE_URL` (defaults to `/api/v1`); for production, route that path to Spring through the same-origin reverse proxy, or set an API URL on a backend configured with appropriate CORS.

### Frontend commands

From `frontend/`:

```powershell
npm install
npm run dev
npm test
npm run build
npm run preview
```

### Available frontend experiences

- Public home and about pages, searchable doctor directory, doctor profiles, and appointment availability.
- Patient registration/sign-in, patient portal, account details, appointment history, slot booking, and eligible appointment cancellation.
- Patient-owned medical records, private report upload/download, prescription printing, and daily medication reminders.
- Patient symptom checker and specialist suggestion (requires a configured AI key), plus Jitsi join links for confirmed appointments.
- Razorpay Checkout for appointment payments (requires test credentials and an explicitly configured amount).
- Doctor appointment schedule with patient details, request confirmation/rejection, appointment completion when the scheduled visit has ended, and appointment-linked clinical records/prescriptions.
- Doctor availability creation and open-slot management.
- Admin overview and live counts, doctor and patient directories, specialization management, and appointment-status updates.
- Compact responsive layouts for mobile, clear validation/server errors, loading/empty states, and 401 session-expiry handling.

Role accounts other than patients are not self-registered. Provision an admin through the bootstrap variables and add doctor accounts in the admin dashboard. Use test accounts only for local development.

### Backend API constraints reflected in the UI

Patients can update their own profile details. The Doctor schedule lists backend-reported open intervals and appointments for the selected date; existing booked availability is not presented as an open slot or offered for deletion. Appointment decisions and cancellation controls follow the backend's actual status transitions and 24-hour cancellation rule.

No sample doctor/appointment responses are bundled into the application; directories, profiles, slots, appointments, and dashboard data are loaded from the API.

Flyway migrations are applied by the backend on startup; validate them against a disposable database before deploying to an existing MySQL instance.

## Notes

- JWT signing keys and database credentials must be provided through the environment or a secrets manager; do not commit real values.
- This sample intentionally does not include refresh tokens, email verification, password reset, or audit logging.
- Appointment time values use the server/database local time without a per-clinic timezone field. Configure hosts consistently and define a clinic timezone before deploying across regions.
