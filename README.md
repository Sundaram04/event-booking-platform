# Eventline

[![Eventline. Discover events, reserve seats, manage listings.](docs/assets/eventline-cover.jpg)](https://sundaram04.github.io/event-booking-platform/)

A three-role event booking platform. Attendees discover events and reserve seats, organizers manage their own listings, and admins control what appears in the public catalog.

[Try the live demo](https://sundaram04.github.io/event-booking-platform/#/login) · [Read the architecture](docs/README.md#architecture) · [Run it locally](#run-it-locally)

[![GitHub Pages workflow](https://github.com/Sundaram04/event-booking-platform/actions/workflows/pages.yml/badge.svg?branch=master)](https://github.com/Sundaram04/event-booking-platform/actions/workflows/pages.yml)

## Try the three-role demo

Start on the **Sign in** page and use the buttons to fill in the fictional test credentials. Every role uses the same browser so that you can see changes across workspaces.

| Sign in as | What to try | What you should see |
| --- | --- | --- |
| **Attendee** | Find **Echoes Music Festival**, select a quantity, and confirm a demo booking. | **My tickets** shows the reservation after a reload, and the seat count updates. |
| **Organizer** | Open **Organizer**, create an event with a future date, and publish it. | The listing appears in **Explore** and can be edited from the organizer workspace. |
| **Admin** | Find the new listing in **Admin**, unpublish it, and enter a reason. | The admin workspace records the reason, and **Explore** hides the event. |

The public site uses browser storage and sample data. Run the full stack locally for server-side authorization, persistent database records, and configurable Google sign-in.

## Engineering decisions

- **Keep seat availability consistent.** Booking and capacity updates lock the same PostgreSQL event row. The booking transaction checks visibility and available capacity before decrementing seats and saving the ticket.
- **Handle booking retries.** Core associates an idempotency key with the caller, event, and request body. A completed retry with matching inputs returns the saved response. Reusing the key with different inputs is rejected.
- **Enforce access on the server.** Spring Security gates API operations by role. The organizer service checks ownership, ticket history uses the authenticated account, and listing moderation requires Admin access.
- **Ship a demo anyone can open.** GitHub Actions lints, tests, and builds the Pages site from the same React codebase used with the full-stack API.

## Architecture

```mermaid
flowchart LR
    Web["React app"] --> Gateway["Spring Cloud Gateway"]
    Gateway --> Core["Spring Boot Core"]
    Core --> Database["PostgreSQL"]
    Core --> User["User Service"]
    User --> Database
    Core --> Kafka["Kafka"]
```

Core owns bookings, the event catalog, authentication, and moderation. User Service provides account-status checks. Both services read the same PostgreSQL account table in the local stack. Core publishes booking-created events to Kafka.

| Area | Implementation |
| --- | --- |
| **Frontend** | React, React Router, Vite |
| **API and access control** | Spring Boot, Spring Cloud Gateway, Spring Security, JWT |
| **Persistence and events** | PostgreSQL, Spring Data JPA, Kafka |
| **Validation and delivery** | JUnit, MockMvc, Node.js tests, Docker Compose, GitHub Actions |

## Run it locally

**Browser demo** · Node.js 24

```bash
cd frontend
npm ci
npm run dev -- --mode pages
```

Open the Eventline path shown by Vite. To run the database-backed app, start the Compose services from the repository root, then run the frontend in its default mode.

```bash
docker compose -f backend/core-service/docker-compose.yml up -d --build
cd frontend
npm ci
npm run dev
```

The [Development and Release Guide](docs/README.md#local-setup) covers local test accounts, health checks, Google OAuth configuration, and troubleshooting.

## Documentation and verification

Read the [full documentation](docs/README.md) directly on GitHub.

| Section | What it covers |
| --- | --- |
| [Architecture](docs/README.md#architecture) | Runtime boundaries, booking consistency, role enforcement, and source entry points |
| [Demo walkthrough](docs/README.md#demo-walkthrough) | Test logins, three-role scenarios, and visible results to check |
| [Development and release](docs/README.md#testing-and-deployment) | Local setup, API smoke checks, Google sign-in configuration, and Pages publishing |

See the [frontend booking tests](frontend/test/demo-booking.test.js), [role behavior tests](frontend/test/demo-roles.test.js), and [backend authorization tests](backend/core-service/src/test/java/com/eventbooking/event_booking_platform/controller/AdminAndGoogleAccessTest.java). The [Pages workflow runs](https://github.com/Sundaram04/event-booking-platform/actions/workflows/pages.yml) show the deployed build.

Photography courtesy of [Yvette de Wit](https://unsplash.com/photos/8XLapfNMW04) and Unsplash contributors ([technology](https://images.unsplash.com/photo-1540575467063-178a50c2df87), [arts](https://images.unsplash.com/photo-1577083552431-6e5fd01aa342), [business](https://images.unsplash.com/photo-1517245386807-bb43f82c33c4), [design](https://images.unsplash.com/photo-1581291518633-83b4ebd1d83e)).
