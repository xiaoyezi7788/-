# Copilot Instructions for MedSched

This document captures the **essential context** required for an AI coding assistant (Copilot / GPT agent) to be productive immediately in this repository.

> ⚠️ There were no existing `.github/copilot-instructions.md` or similar files; the content below combines insights from the README, source code and tests.

---

## 1. Big‑picture architecture

- **Backend** is a single Spring Boot 3.4 application written in Java 17.  It exposes a JSON REST API under `/api/*` and a websocket endpoint at `/ws/queue`.
- **Frontend prototypes** are extremely thin:
  - static HTML/JS pages (`src/main/resources/static/{doctor,admin,patient}.html`) used by doctors and administrators
  - an ArkUI HarmonyOS patient app under `arkui-patient` – this is ArkTS/Ets code, not typical web code.  The patient.html page exists only for quick browser testing.
- **Domain logic** lives in `com.harmony.medsched.service.SchedulingService` plus `SchedulingPolicyService`.  Controllers are mere adapters that call service methods.
- **Data layer** uses Spring Data JPA.  Entities are under `entity/`, repositories under `repository/`; custom queries are declared using method names and occasionally `@Query` (see `AppointmentRepository` for examples of queries used by scheduling code).
- **Authentication** is custom and extremely lightweight:
  - `AuthService` maintains an in‑memory `Map<String,Session>` with a random token and expiry; this is used by `AuthInterceptor` (registered via `WebConfig`) to protect `/api/**` paths.
  - No Spring Security; tokens are `Bearer <token>` in `Authorization` header.
  - Roles are simple enum `Role` (PATIENT, DOCTOR, ADMIN).  `AuthInterceptor` rejects mismatched roles.
  - Controllers extract the principal using `AuthRequestUtil.principal(request)` and service methods call `requirePatient(principal)` / `requireDoctor(...)` for authorization.
- **Concurrency**: `SchedulingService` uses `doctorLocks` (a `ConcurrentHashMap<Long,Object>`) to synchronise queue modifications per doctor.  Dispatch state for dynamic scheduling is kept in `dispatchStates` map.
- **WebSocket**: `QueueWebSocketHandler` manages sessions; `QueueRealtimeService.notifyQueueChanged(...)` broadcasts `QueueEventMessage`.  The ArkUI client and static pages all open `ws://localhost:8080/ws/queue` to receive events.

## 2. Developer workflows

- **Build & run**
  ```powershell
  mvn spring-boot:run               # run with embedded H2
  mvn spring-boot:run -Dspring-boot.run.profiles=mysql  # use MySQL
  .\start-dev.ps1                  # Windows PowerShell wrapper
  .\start-dev-bg.ps1              # background service
  .\stop-dev.ps1                   # stop
  ```
- **Test**
  - Unit tests live in `src/test/java/com/harmony/medsched/` (see `SchedulingPolicyServiceTest`).
  - There are a couple of integration tests that spin up the context (`SchedulingFlowIntegrationTest`, `AdminApiIntegrationTest`).  Run all with `mvn test`.
- **Postman**
  - Import `postman/medsched.postman_collection.json` and `medsched.local.postman_environment.json`.
  - Execute `Auth/*` folder first to populate `{{patientToken}}`, `{{doctorToken}}`, `{{adminToken}}`.
  - Then run `Patient`, `Doctor`, `Admin` folders in order.
- **HarmonyOS ArkUI patient app**
  - Entry point: `arkui-patient/entry/src/main/ets/pages/Index.ets`.
  - Common helpers: `ApiClient.ets`, `LocationService.ets`, `QueueWsClient.ets`.
  - Default backend URL is `http://10.0.2.2:8080`; change to host LAN IP when testing on device.  See `arkui-patient/README.md` for more.

## 3. Project conventions & patterns

- **DTOs** are immutable records located in `dto/`.  Validation annotations live on request records (e.g. `AppointmentCreateRequest` uses `@Valid` in controllers).
- **Entities** use JPA annotations and `@ManyToOne`/`@OneToMany` relationships.  `createdAt`, `updatedAt` are handled manually.
- **Service design**: most business logic is in `SchedulingService`.  Methods are annotated with `@Transactional` or `@Transactional(readOnly=true)`; keep this pattern when adding new operations.
- **Error handling**: `BusinessException` (in `exception/`) carries an `HttpStatus`. Controllers do not catch it; a global `@ControllerAdvice` (look for it) maps it to responses.
- **Endpoints**:
  - `/api/auth/login` & `/api/auth/register` (patient registration)
  - `/api/patient/**`, `/api/doctor/**`, `/api/admin/**` follow typical CRUD/command naming.  Look at existing controller methods for examples.
- **Scheduling algorithm**:
  - Used by doctor call-next flow (`callNext` method).  It selects the next appointment considering initial vs return visits.
  - Weight based scheduling can be adjusted via admin API (`/api/admin/scheduling-policy`).  Default is 2:1 (initial:return).
  - For admin debugging there is an API to compare a fixed sequence vs dynamic sequence (`/compare` endpoint) which mirrors the logic in `SchedulingPolicyService.compareWithFixedPolicy`.
- **WebSocket message format**: `QueueEventMessage` has fields `{doctorId, visitDate, eventType, appointmentId, type}`.  All clients listen for `