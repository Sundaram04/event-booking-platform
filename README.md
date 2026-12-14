# Eventline | Event Booking Platform

Explore events, reserve tickets, and publish listings as an organizer.

[Open the GitHub Pages demo](https://sundaram04.github.io/event-booking-platform/)

## Try the demo

1. Open **Explore** and filter by category, city, or price.
2. Choose an event, select a ticket quantity, and confirm a demo booking.
3. Open **My tickets** to see your confirmation. Availability and tickets persist in this browser.
4. Open **Organizer** and enter the organizer demo to publish, edit, or remove a listing you created.

The GitHub Pages build uses fictional events and browser storage. It runs without a sign-in server or payments. Demo venues are illustrative. For a clean demo, use a new browser profile or clear this site's data.

## Full-stack development

The React app uses the Spring Cloud gateway on port 8080. The gateway routes event, authentication, and booking calls to Spring Boot Core on port 8083. Core persists seats and tickets in PostgreSQL, and checks booking account status with User Service on port 8081. The local services read the same account table. Core publishes booking events to Kafka.

Use Java 26, Maven, Node.js 24, PostgreSQL and Kafka. The existing [Compose stack](backend/core-service/docker-compose.yml) is the containerized alternative for the backend and its dependencies.

- Create the PostgreSQL database `event_booking_db` and configure `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` for both Java services.
- Set `JWT_SECRET` for Core and point `KAFKA_BOOTSTRAP` to your development broker. Set `USER_SERVICE_URL` if User Service is not running on localhost:8081.
- In separate terminals, run `mvn -f backend/user-service/pom.xml spring-boot:run`, `mvn -f backend/core-service/pom.xml spring-boot:run`, and `mvn -f backend/api-gateway/pom.xml spring-boot:run`.
- From `frontend`, run `npm ci` followed by `npm run dev`. Register an attendee through the app. Grant the organizer role through the database in a trusted development or administration session, then sign in again. Public registration creates attendee accounts.
- Set `VITE_API_URL` to a gateway URL when the frontend cannot use the development proxy. Use the same origin or configure CORS for your deployed frontend.

The full-stack app supports discovery, sign-in, reservations, and account-specific ticket history. The organizer workspace shows listings owned by the signed-in account. Seat availability is read from PostgreSQL and protected by row locking during booking and capacity updates.

## Checks and Pages build

From `frontend`, run `npm run lint`, `npm test`, and `npm run build -- --mode pages`. Then run `npm run preview -- --mode pages` to verify the same base path and hash routes used in the published demo.

GitHub Actions checks the frontend and publishes the Pages build on pushes to `master`. Set **Settings → Pages → Source** to **GitHub Actions**. The build also runs on pull requests.

Photo credits: [concert](https://unsplash.com/photos/8XLapfNMW04), [technology](https://images.unsplash.com/photo-1540575467063-178a50c2df87), [arts](https://images.unsplash.com/photo-1577083552431-6e5fd01aa342), [business](https://images.unsplash.com/photo-1517245386807-bb43f82c33c4), [design](https://images.unsplash.com/photo-1581291518633-83b4ebd1d83e). Images from Unsplash.
