# ŞarjBul – EV Charging Station Finder & Reservation System

A full-stack web application where electric vehicle drivers find charging stations by city and connector type, reserve a time slot and review stations. Operators manage their charging units and approve reservation requests; admins manage users and import station data from the **Open Charge Map API**.

Built as an individual term project for a Web Design and Programming course, and deployed on **AWS EC2**.

<!-- Screenshots: put the images in docs/screenshots, then delete this line and the closing line below
## Screenshots

| Station search | Reservation | Admin panel |
|---|---|---|
| ![Station search](docs/screenshots/stations.png) | ![Reservation](docs/screenshots/reservation.png) | ![Admin panel](docs/screenshots/admin.png) |
-->

## Highlights

- **Operator-approved reservations** with overlap prevention on the same charging unit
- **Automatic status updates** by a scheduled job that runs every minute (no-show, expired, completed)
- **Charging log** with energy (kWh) and cost calculated for every completed session
- **Station import by city** from Open Charge Map, skipping duplicates
- **Role-based access** for users, operators and admins with Spring Security
- **Single-jar deployment**: React app, REST API and admin panel served from one address

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.5 (Web, Data JPA, Security, Validation) |
| Frontend | React 19, Vite, React Router, Axios |
| Admin panel | Thymeleaf |
| Database | MySQL 8 |
| External API | Open Charge Map |
| Deployment | AWS EC2 (Ubuntu 24.04), systemd |

## Architecture

```
Browser
  ├─ /            React (users and operators)
  ├─ /api/**      Spring Boot REST API  ──►  Open Charge Map
  └─ /admin/**    Thymeleaf admin panel
                        │
                        ▼
                      MySQL
```

## Roles

| Role | What they can do |
|---|---|
| **User** | Search stations, reserve, cancel, check in, finish charging, see charging history, write reviews |
| **Operator** | Everything a user can do, plus manage unit prices and statuses and approve or reject requests for assigned stations |
| **Admin** | Manage users and roles, assign stations to operators, import stations, view reservations and logs |

## Reservation flow

```
PENDING ──► APPROVED ──► IN_PROGRESS ──► COMPLETED + charging log
   │            │
   │            ├─ NO_SHOW     not checked in within 15 min of the start time (automatic)
   │            └─ CANCELLED   cancelled by the user
   ├─ REJECTED     rejected by the operator
   ├─ EXPIRED      no decision within 15 min of the start time (automatic)
   └─ CANCELLED    cancelled by the user
```

- Slots start every 15 minutes, up to 7 days ahead.
- Energy = power (kW) × duration (h); cost = energy × price per kWh.

## Database

| Table | Description |
|---|---|
| `users` | Accounts with a role (USER, OPERATOR, ADMIN) |
| `stations` | Charging stations, optionally assigned to an operator |
| `connector_types` | Connector types (Type 2, CCS, ...), AC or DC |
| `charging_units` | Units of a station: connector, power, price, status |
| `reservations` | Reservations of a unit by a user |
| `charging_logs` | Completed sessions with energy and cost |
| `reviews` | Station ratings and comments |

## REST API

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login`, `/api/auth/logout` | Public |
| GET | `/api/stations`, `/api/stations/{id}`, `/api/stations/cities`, `/api/stations/connector-types` | Public |
| GET / POST | `/api/stations/{id}/reviews` | Read: public, write: user |
| PUT / DELETE | `/api/reviews/{id}` | Review owner |
| POST | `/api/reservations` | User |
| POST | `/api/reservations/{id}/cancel`, `/check-in`, `/finish` | Reservation owner |
| GET | `/api/reservations/my`, `/api/charging-logs/my` | User |
| GET / PUT | `/api/profile`, `/api/profile/password` | User |
| GET | `/api/operator/stations`, `/api/operator/reservations` | Operator |
| PUT | `/api/operator/units/{id}` | Operator |
| POST | `/api/operator/reservations/{id}/approve`, `/reject` | Operator |

Authentication is session-based and passwords are stored as BCrypt hashes.

## Run locally

**Requirements:** Java 21, Node.js, Docker and a free [Open Charge Map](https://openchargemap.org) API key

1. Start MySQL:
   ```bash
   docker run -d --name arac-sarj -p 3307:3306 \
     -e MYSQL_ROOT_PASSWORD=your_password \
     -e MYSQL_DATABASE=aracsarj_db mysql:8.0
   ```
2. Create the local settings file and fill in your own values (it is ignored by Git):
   ```bash
   cd backend/src/main/resources
   cp application-local.properties.example application-local.properties
   ```
3. From the project root, start the backend (http://localhost:8080):
   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```
4. In a second terminal, start the frontend (http://localhost:5173):
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
5. Sign in at http://localhost:8080/admin with `admin@sarjbul.com` and your `ADMIN_PASSWORD`, then import stations for a city.

## Deployment

`./build.sh` packages the React build and the backend into a single jar. The EC2 setup steps are in [DEPLOY.md](DEPLOY.md) (in Turkish).

## Author

**Melike Yıldız** – [GitHub](https://github.com/Mellikke)
