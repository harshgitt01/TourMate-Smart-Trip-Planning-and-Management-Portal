# TourMate

A trip booking site. Travellers browse destinations, hold seats, pay and download tickets. Admins manage the catalog and bookings.

React 19 and Vite on the front, Spring Boot 3 (Java 21) microservices with MySQL on the back.

## How it fits together

| Part | Port | What it does |
|---|---|---|
| `frontend` | 5173 (dev), 3000 (Docker) | React app |
| `api-gateway` | 8090 | The only entry point the browser uses |
| `auth-service` | 8081 | Accounts, login, password reset |
| `catalog-service` | 8082 | Destinations, packages, seat counts |
| `booking-service` | 8083 | Bookings, payments, refunds |
| `feedback-service` | 8084 | Reviews and ratings |
| `common` | none | JWT, security and error handling shared by the four services |

Each service has its own database, created on first start.

### Booking and payment

1. Booking holds the seats and creates a `PENDING` booking. The server takes the price from the catalog.
2. The traveller pays. `booking-service` checks with Stripe before marking the booking `CONFIRMED`.
3. Unpaid bookings expire after 30 minutes (`BOOKING_HOLD_MINUTES`) and their seats go back on sale.
4. Cancelling before the travel date releases the seats and refunds the payment in full.

## Run it with Docker

```bash
cp .env.example .env    # then fill in the required values
docker compose up --build
```

Open http://localhost:3000. Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` in `.env` before the first start to get an admin account.

## Run it for development

You need Java 21, Maven, Node 22 and MySQL 8.

```bash
cp .env.example .env    # then fill in the required values

cd backend/travel
mvn install -DskipTests

# One terminal each
mvn -pl auth-service spring-boot:run
mvn -pl catalog-service spring-boot:run
mvn -pl booking-service spring-boot:run
mvn -pl feedback-service spring-boot:run
mvn -pl api-gateway spring-boot:run

# And one more
cd frontend && npm install && npm run dev
```

Open http://localhost:5173. The services read `.env` from the repository root. In an IDE, use each service's own folder as the working directory.

## Settings

Everything is listed in [.env.example](.env.example).

- `PAYMENTS_MODE=demo` simulates payments, so anyone can confirm a booking without paying. Use it only for local work and demos.
- `PAYMENTS_MODE=stripe` needs `STRIPE_SECRET_KEY` and `VITE_STRIPE_PUBLISHABLE_KEY`.
- `LOG_RESET_LINKS=true` prints password reset links in the log, for working without email. Keep it off anywhere public.

## Tests

```bash
cd backend/travel && mvn verify     # uses in-memory H2, no MySQL needed
cd frontend && npm run lint && npm run build
```

GitHub Actions runs both on every push.
