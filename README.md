# VoltSpot — EV Charging Station Booking System

VoltSpot is a cloud deployed EV charging station booking system. It includes a Spring Boot REST API, a static browser based frontend, JWT authentication, role based access control, Railway PostgreSQL persistence and request logging suitable for multi instance deployment evidence.

## Live Deployment

| Component | URL |
|---|---|
| Frontend | https://frontend-production-93c5.up.railway.app |
| Backend API | https://web-production-d46e7.up.railway.app |
| Stations endpoint | https://web-production-d46e7.up.railway.app/api/stations |

The deployed backend is hosted on Railway and connected to Railway PostgreSQL. The frontend is also hosted on Railway as a separate static service.

## Demo Accounts

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Driver | `driver1` | `driver123` |
| Driver | `driver2` | `driver123` |

## Main Features

### Driver Features

- Browse EV charging stations on a Leaflet/OpenStreetMap map.
- View stations, connectors, connector types, and charging power.
- Select a date and view available charging slots.
- Create a booking for a real available charging slot.
- View own bookings.
- Modify own bookings by moving them to another available slot.
- Cancel own bookings.

### Admin Features

- View and manage all bookings.
- Create bookings for selected drivers.
- Manage users.
- Manage charging stations.
- Manage connectors.
- Manage available charging slots.
- View booking status and driver ownership.

### Security and RBAC

- Authentication uses JWT tokens.
- Passwords are stored with BCrypt hashing.
- `DRIVER` users can only manage their own bookings.
- `ADMIN` users can manage users, stations, connectors, slots, and all bookings.
- Backend authorization is enforced server-side through Spring Security and service-layer ownership checks.

## Technology Stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.2.0 |
| Security | Spring Security, JWT |
| Persistence | Spring Data JPA, Hibernate |
| Local database | H2 in-memory database |
| Deployed database | Railway PostgreSQL |
| Frontend | HTML5, CSS3, Vanilla JavaScript |
| Map | Leaflet.js with OpenStreetMap/CARTO tiles |
| Deployment | Railway |
| Testing | JUnit / Spring Boot integration tests, Maven Surefire |

## Project Structure

```text
ev-charging-complete-team3/
├── backend/
│   ├── pom.xml
│   ├── railway.toml
│   └── src/
│       ├── main/
│       │   ├── java/com/evcharging/
│       │   └── resources/application.properties
│       └── test/
├── frontend/
│   ├── index.html
│   ├── package.json
│   └── railway.toml
├── docs/
│   ├── DEPLOYMENT_EVIDENCE.md
│   ├── ORAL_DEFENSE_NOTES.md
│   └── TESTING_EVIDENCE.md
├── .env.template
├── .gitignore
├── Procfile
├── railway.toml
└── README.md
```

## Backend Design

The backend follows a layered Spring Boot architecture:

- **Controllers** handle HTTP requests and responses.
- **Services** contain business logic, validation, RBAC ownership checks and booking rules.
- **Repositories** use Spring Data JPA for database access.
- **Entities** model users, stations, connectors, slots and bookings.
- **Security filters** validate JWT tokens and populate the Spring Security context.

The main domain entities are:

- `User`
- `ChargingStation`
- `Connector`
- `ChargingSlot`
- `Booking`

Bookings are directly linked to charging slots. This prevents arbitrary time reservations and makes availability checks more reliable.

## Booking Rules

The booking flow is built around real charging slots:

- A booking must reference an existing `ChargingSlot`.
- A slot cannot be double booked while a confirmed booking exists.
- Drivers can only modify or cancel their own bookings.
- Admins can manage bookings across all drivers.
- Cancelled bookings are kept as historical records instead of being physically deleted.

Concurrent booking protection is handled with transactional service methods and pessimistic locking on the relevant slot row.

## Request Logging

The backend includes a custom request logging filter. Each request log records:

- timestamp
- HTTP method
- request URI
- response status code
- processing duration in milliseconds
- instance identifier

Example deployed log format:

```text
[REQUEST_LOG] timestamp=2026-05-15T05:24:50Z method=GET uri=/api/connectors/station/1 status=200 duration_ms=86 instance=railway-web-1
```

In the Railway deployment, the instance identifier is configured as:

```text
INSTANCE_ID=railway-web-1
```

## Local Development

### Requirements

- Java 17
- Maven or IntelliJ IDEA with Maven support
- Modern browser

### Run the Backend Locally

From the backend directory:

```bash
cd backend
mvn spring-boot:run
```

The backend starts on:

```text
http://localhost:8080
```

Local development uses H2 by default.

Test the backend:

```text
http://localhost:8080/api/stations
```

### Run the Frontend Locally

The frontend is a static HTML application. It can be opened directly in a browser or served with a simple local server.

Example using Python:

```bash
cd frontend
python -m http.server 5500
```

Then open:

```text
http://localhost:5500
```

For local backend testing, the frontend should use:

```text
http://localhost:8080/api
```

For deployed testing, the submitted frontend points to:

```text
https://web-production-d46e7.up.railway.app/api
```

## Automated Tests

The backend includes Spring Boot integration tests.

Run from the backend directory:

```bash
cd backend
mvn test
```

The final verified test run reported:

```text
Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

The tests cover authentication, RBAC, booking validation, duplicate booking prevention, admin booking creation, booking reassignment, slot validation, connector retrieval and protected endpoint access.

## Deployment Configuration

The system is deployed on Railway as three services:

| Railway Service | Purpose |
|---|---|
| `web` | Spring Boot backend |
| `frontend` | Static frontend |
| `Postgres` | PostgreSQL database |

### Backend Railway Settings

The backend service uses the `backend` directory as its root.

Build command:

```bash
mvn clean package -DskipTests
```

Start command:

```bash
java -jar target/ev-charging-backend-1.0.0.jar --server.port=$PORT
```

Required backend environment variables:

```env
DB_JDBC_URL=jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}
DB_USERNAME=${{Postgres.PGUSER}}
DB_PASSWORD=${{Postgres.PGPASSWORD}}
DB_DRIVER=org.postgresql.Driver
HIBERNATE_DIALECT=org.hibernate.dialect.PostgreSQLDialect
DDL_AUTO=update
H2_CONSOLE_ENABLED=false
JWT_SECRET=<secret-value-set-in-railway>
JWT_EXPIRATION_MS=86400000
CORS_ALLOWED_ORIGINS=*
INSTANCE_ID=railway-web-1
```

### Frontend Railway Settings

The frontend service uses the `frontend` directory as its root.

The frontend is served through the `serve` package using:

```json
{
  "scripts": {
    "start": "serve -s . -l $PORT"
  },
  "dependencies": {
    "serve": "^14.2.4"
  }
}
```

The deployed frontend uses the Railway backend API URL.

## API Overview

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/auth/login` | Login and receive JWT |
| `POST` | `/api/auth/register` | Register a driver account |

### Stations

| Method | Endpoint | Role |
|---|---|---|
| `GET` | `/api/stations` | Public |
| `GET` | `/api/stations/{id}` | Public |
| `POST` | `/api/stations` | Admin |
| `PUT` | `/api/stations/{id}` | Admin |
| `DELETE` | `/api/stations/{id}` | Admin |

### Connectors

| Method | Endpoint | Role |
|---|---|---|
| `GET` | `/api/connectors` | Public |
| `GET` | `/api/connectors/{id}` | Public |
| `GET` | `/api/connectors/station/{stationId}` | Public |
| `POST` | `/api/connectors/station/{stationId}` | Admin |
| `PUT` | `/api/connectors/{id}` | Admin |
| `DELETE` | `/api/connectors/{id}` | Admin |

### Charging Slots

| Method | Endpoint | Role |
|---|---|---|
| `GET` | `/api/slots` | Admin |
| `GET` | `/api/slots/{id}` | Admin |
| `GET` | `/api/slots/connector/{connectorId}/all?date=YYYY-MM-DD` | Public |
| `POST` | `/api/slots` | Admin |
| `PUT` | `/api/slots/{id}` | Admin |
| `DELETE` | `/api/slots/{id}` | Admin |

### Bookings

| Method | Endpoint | Role |
|---|---|---|
| `GET` | `/api/bookings/my` | Driver/Admin |
| `GET` | `/api/bookings` | Admin |
| `GET` | `/api/bookings/{id}` | Owner/Admin |
| `POST` | `/api/bookings` | Driver/Admin |
| `POST` | `/api/bookings/admin` | Admin |
| `PUT` | `/api/bookings/{id}` | Owner/Admin |
| `DELETE` | `/api/bookings/{id}` | Owner/Admin |

### Users

| Method | Endpoint | Role |
|---|---|---|
| `GET` | `/api/users` | Admin |
| `GET` | `/api/users/{id}` | Admin |
| `POST` | `/api/users` | Admin |
| `PUT` | `/api/users/{id}` | Admin |
| `DELETE` | `/api/users/{id}` | Admin |


## Deployment Screenshots

### Frontend — Charging Stations Map

![Charging Stations Map](Deployment%20Screenshots/Screenshot%202026-05-15%20082920.png)

The deployed frontend showing the interactive Leaflet/OpenStreetMap map with EV charging stations listed and pinned across London.

### Backend API — Stations Endpoint

![Stations API Response](Deployment%20Screenshots/Screenshot%202026-05-15%20083123.png)

Raw JSON response from the deployed backend at `/api/stations`, confirming the API is live and returning station data.

### Railway Dashboard — Services Overview

![Railway Dashboard](Deployment%20Screenshots/Screenshot%202026-05-15%20083225.png)

Railway project dashboard showing the three deployed services: `web` (Spring Boot backend), `Postgres` (database), and `frontend` (static site).

### Railway Deploy Logs — Request Logging

![Deploy Logs](Deployment%20Screenshots/Screenshot%202026-05-15%20083259.png)

Backend deploy logs on Railway showing the custom `RequestLoggingFilter` output with timestamps, HTTP methods, URIs, status codes, durations, and the `instance=railway-web-1` identifier.

### Railway HTTP Logs — API Traffic

![HTTP Logs](Deployment%20Screenshots/Screenshot%202026-05-15%20083318.png)

Railway HTTP logs showing live API traffic including GET, POST, and OPTIONS requests to `/api/stations`, `/api/auth/login`, `/api/connectors`, `/api/slots`, and `/api/bookings` — all returning `200` status.

### Railway HTTP Logs — Booking Operations

![HTTP Logs Continued](Deployment%20Screenshots/Screenshot%202026-05-15%20083332.png)

Continued HTTP logs showing booking CRUD operations: GET, PUT, and DELETE requests to `/api/bookings` endpoints, all returning `200` status.

### Frontend — Booking a Charging Slot

![Booking Flow](Deployment%20Screenshots/Screenshot%202026-05-15%20083412.png)

A driver selecting a date, viewing available time slots for a connector, and receiving a "Booking confirmed!" notification after booking.

### Frontend — My Bookings View

![My Bookings](Deployment%20Screenshots/Screenshot%202026-05-15%20083430.png)

The driver's My Bookings panel showing a cancelled booking and a confirmed booking, with Modify and Cancel action buttons.

### Frontend — Admin Bookings Management

![Admin Dashboard](Deployment%20Screenshots/Screenshot%202026-05-15%20083447.png)

The admin dashboard displaying all bookings across drivers with booking statuses (CONFIRMED, CANCELLED) and management actions.

### Frontend — Driver View with DevTools

![Driver View with DevTools](Deployment%20Screenshots/Screenshot%202026-05-15%20083630.png)

Driver's My Bookings view alongside the browser DevTools, showing successful API responses from the deployed Railway backend.

## Deployment Evidence

Deployment evidence is documented in:

```text
docs/DEPLOYMENT_EVIDENCE.md
```

Testing evidence is documented in:

```text
docs/TESTING_EVIDENCE.md
```
