# Eventline documentation

Eventline is a three-role event booking platform. Attendees reserve seats, organizers publish listings, and admins moderate the public catalog.

[Live demo](https://sundaram04.github.io/event-booking-platform/#/login) · [Project overview](../README.md)

[Architecture](#architecture) · [Booking flow](#booking-flow) · [Roles and access](#roles-and-access) · [Demo walkthrough](#demo-walkthrough) · [Local setup](#local-setup) · [Testing and deployment](#testing-and-deployment)

## Architecture

The GitHub Pages demo runs in the browser and stores sample listings and reservations locally. The full-stack app uses the same React frontend with Spring services, PostgreSQL, and Kafka.

```mermaid
flowchart TD
    Web["React frontend"] --> Gateway["Spring Cloud Gateway"]
    Gateway --> Core["Spring Boot Core"]
    Core --> Users["User Service"]
    Core --> Database["PostgreSQL"]
    Users --> Database
    Core --> Kafka["Kafka"]
```

| Component | Responsibility |
| --- | --- |
| React frontend | Event discovery, sign-in, ticket history, and role-specific workspaces. |
| Spring Cloud Gateway | Routes requests to the Core and User Service APIs. |
| Core Service | Handles the event catalog, bookings, sign-in, organizer operations, and moderation. |
| User Service | Looks up account status using the shared PostgreSQL account table. |
| PostgreSQL | Stores accounts, events, tickets, and saved idempotency responses. |
| Kafka | Receives booking-created events from Core. |

[Gateway routes](../backend/api-gateway/src/main/resources/application.yaml) · [Docker Compose services](../backend/core-service/docker-compose.yml)

## Booking flow

1. An attendee submits a seat quantity and an idempotency key. Core identifies the caller from the token and associates the key with the caller, event, and request body.
2. Core checks account status and locks the event row in PostgreSQL. It verifies that the event is published and has enough seats. Organizer capacity updates use the same row lock.
3. The booking transaction decrements availability and saves the confirmed ticket. Core also publishes a booking-created event to Kafka.
4. Core saves the response for replay. A matching retry with a completed key receives the saved response. Reusing a key with different inputs is rejected.

Booking persistence, completion of the replay record, and Kafka acknowledgement happen across separate write steps. If the process stops after the booking commits, a replay record can stay pending.

[Booking controller](../backend/core-service/src/main/java/com/eventbooking/event_booking_platform/controller/BookingController.java) · [Booking service](../backend/core-service/src/main/java/com/eventbooking/event_booking_platform/service/BookingService.java)

## Roles and access

| Role | Full-stack permissions |
| --- | --- |
| Attendee | Book published events and view tickets for the signed-in account. |
| Organizer | Create and manage owned listings. Capacity edits preserve already booked seats. |
| Admin | Change listing visibility. Moderation retains the latest reason, actor, and timestamp. |

Spring Security enforces API roles, and Core checks record ownership. For Google sign-in, Core verifies the Google ID token before issuing an Eventline JWT. Returning Google users are identified by their provider subject.

[Security rules](../backend/core-service/src/main/java/com/eventbooking/event_booking_platform/config/SecurityConfig.java) · [Google sign-in endpoint](../backend/core-service/src/main/java/com/eventbooking/event_booking_platform/controller/GoogleAuthController.java)

## Demo walkthrough

Open the [live sign-in page](https://sundaram04.github.io/event-booking-platform/#/login). Use the role buttons to fill in the fictional demo credentials. Stay in one browser so that the listing and reservation are available as you switch roles.

| Role | Demo email | Demo password |
| --- | --- | --- |
| Attendee | `attendee@eventline.example` | `EventlineAttendee!27` |
| Organizer | `organizer@eventline.example` | `EventlineOrganizer!27` |
| Admin | `admin@eventline.example` | `EventlineAdmin!27` |

1. **Organizer.** Create an event with a future date and at least two seats. Publish it and confirm it appears in **Explore**.
2. **Attendee.** Sign out and sign in as Attendee. Find the event, reserve two seats, and check **My tickets**. Reload to confirm the reservation is still visible and check that the available seat count decreased.
3. **Admin.** Sign out and sign in as Admin. Unpublish the same event and enter a reason. Confirm the reason appears in **Admin** and the listing is hidden from **Explore**.

## Local setup

Use Node.js 24 for the frontend. Docker Compose builds and starts the Java services, PostgreSQL, and Kafka.

### Browser demo

```bash
cd frontend
npm ci
npm run dev -- --mode pages
```

Open the Eventline path shown by Vite.

### Full stack

From the repository root, start the services and then run the frontend.

```bash
docker compose -f backend/core-service/docker-compose.yml up -d --build
cd frontend
npm ci
npm run dev
```

Vite proxies API requests to the gateway. Check the catalog endpoint at `http://localhost:8080/api/v1/events` before signing in.

Set `EVENTLINE_PROFILES=demo-accounts` in the Compose environment before starting Core to seed the documented accounts in a disposable database. When starting Core directly, use `SPRING_PROFILES_ACTIVE=demo-accounts`.

To enable Google sign-in in the full stack, supply `GOOGLE_CLIENT_ID` as the Google Web OAuth client ID. Authorize the frontend origin, typically `http://localhost:5173` for Vite, and add your Google account as a test user if the consent configuration requires it.

[Vite configuration](../frontend/vite.config.js) · [Demo account seeding](../backend/core-service/src/main/java/com/eventbooking/event_booking_platform/config/DemoAccounts.java) · [Google Identity Services setup](https://developers.google.com/identity/gsi/web/guides/get-google-api-clientid)

## Testing and deployment

Run these commands from `frontend/` to check and preview the GitHub Pages build.

```bash
npm run lint
npm test
npm run build -- --mode pages
npm run preview -- --mode pages
```

GitHub Actions runs the frontend checks for pushes and pull requests targeting `master`. Successful builds on `master` can publish the Pages artifact. The Compose stack is used for local full-stack development.

| Check | Source |
| --- | --- |
| Booking and browser persistence | [Frontend booking tests](../frontend/test/demo-booking.test.js) |
| Role permissions in the demo | [Frontend role tests](../frontend/test/demo-roles.test.js) |
| Admin and Google access at the API | [Backend authorization tests](../backend/core-service/src/test/java/com/eventbooking/event_booking_platform/controller/AdminAndGoogleAccessTest.java) |
| Build and deployment | [Pages workflow](../.github/workflows/pages.yml) · [Workflow runs](https://github.com/Sundaram04/event-booking-platform/actions/workflows/pages.yml) |
