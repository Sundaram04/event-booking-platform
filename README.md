# Eventline | Event Booking Platform

Explore events, reserve tickets, and publish listings as an organizer.

[Open the GitHub Pages demo](https://sundaram04.github.io/event-booking-platform/)

## Try the demo

Use **Sign in** to choose one of the three public demo accounts.

| Role | Demo email | Demo password | Workflow |
| --- | --- | --- | --- |
| Attendee | `attendee@eventline.example` | `EventlineAttendee!27` | Explore events, reserve tickets, and view booking history. |
| Organizer | `organizer@eventline.example` | `EventlineOrganizer!27` | Create, edit, and remove your own listings. |
| Admin | `admin@eventline.example` | `EventlineAdmin!27` | Review all listings, unpublish or republish an event, and record a reason. |

The GitHub Pages build uses fictional accounts and events. Bookings, event edits, and moderation persist in the same browser. To see an Organizer's event as an Admin or Attendee, sign out and sign in with the other role in that browser. No payments are processed.


## Full-stack development

The React app uses the Spring Cloud gateway on port 8080. The gateway routes event, authentication, and booking calls to Spring Boot Core on port 8083. Core persists seats and tickets in PostgreSQL, and checks booking account status with User Service on port 8081. The local services read the same account table. Core publishes booking events to Kafka.

Use Java 26, Maven, Node.js 24, PostgreSQL and Kafka. The existing [Compose stack](backend/core-service/docker-compose.yml) is the containerized alternative for the backend and its dependencies.

- Create the PostgreSQL database `event_booking_db` and configure `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` for both Java services.
- Set `JWT_SECRET` for Core and point `KAFKA_BOOTSTRAP` to your development broker. Set `USER_SERVICE_URL` if User Service is not running on localhost:8081.
- In separate terminals, run `mvn -f backend/user-service/pom.xml spring-boot:run`, `mvn -f backend/core-service/pom.xml spring-boot:run`, and `mvn -f backend/api-gateway/pom.xml spring-boot:run`.
- From `frontend`, run `npm ci` followed by `npm run dev`. Register an attendee through the app. Public registration and new Google sign-ins create attendee accounts. Grant privileged roles through a trusted administration process.
- Set `VITE_API_URL` to a gateway URL when the frontend cannot use the development proxy. Use the same origin or configure CORS for your deployed frontend.

The full-stack app supports discovery, sign-in, reservations, and account-specific ticket history. The organizer workspace shows listings owned by the signed-in account. Seat availability is read from PostgreSQL and protected by row locking during booking and capacity updates.

### Local test roles

For a disposable development database, start Core with `SPRING_PROFILES_ACTIVE=demo-accounts` to seed the three accounts above. If you use the Compose stack, set `EVENTLINE_PROFILES=demo-accounts` before starting it. The profile creates accounts only if they do not already exist. Keep the profile disabled on shared or production deployments.

### Google Sign-In

1. Create a **Web application** OAuth client in Google Cloud. Add `http://localhost:5173` to its authorized JavaScript origins for Vite development, or add your full-stack site's HTTPS origin when deployed.
2. Set `GOOGLE_CLIENT_ID` to that Web client ID when starting Core. No Google client secret is needed for this ID-token flow.
3. Open the full-stack frontend through the same origin as its API or its development proxy. The **Sign in with Google** button appears on the sign-in page. If the Google OAuth app is in Testing mode, add your Google account as a test user in Google Cloud.

The backend verifies Google's signature, issuer, audience, expiry, and a single-use nonce before starting an Eventline session. Google identities are stored by provider subject. Existing password accounts keep their original sign-in method. The separately hosted GitHub Pages demo uses the test email and password pairs above.


## Checks and Pages build

From `frontend`, run `npm run lint`, `npm test`, and `npm run build -- --mode pages`. Then run `npm run preview -- --mode pages` to verify the same base path and hash routes used in the published demo.

GitHub Actions checks the frontend and publishes the Pages build on pushes to `master`. Set **Settings → Pages → Source** to **GitHub Actions**. The build also runs on pull requests.

Photo credits: [concert](https://unsplash.com/photos/8XLapfNMW04), [technology](https://images.unsplash.com/photo-1540575467063-178a50c2df87), [arts](https://images.unsplash.com/photo-1577083552431-6e5fd01aa342), [business](https://images.unsplash.com/photo-1517245386807-bb43f82c33c4), [design](https://images.unsplash.com/photo-1581291518633-83b4ebd1d83e). Images from Unsplash.
