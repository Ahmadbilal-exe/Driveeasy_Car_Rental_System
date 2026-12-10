<<<<<<< HEAD
# DriveEasy — Car Rental and Fleet Management System (CRFMS)

A full-stack Java 21 + Spring Boot + MySQL 8 + Thymeleaf web application for managing car rentals, branch operations, fleet maintenance, driver assignments, customer verification, inspections, invoicing, notifications, and reporting.

## Features

- **5 Role-Based Portals**: `ADMIN`, `BRANCH_STAFF`, `FLEET_MANAGER`, `DRIVER`, and `CUSTOMER`.
- **Authentication & Security**: BCrypt password hashing, Spring Security RBAC, CSRF protection, account activation/deactivation, IDOR protection on bookings/invoices/files, and environment-variable secret management.
- **Public Landing & Vehicle Search**: Filter by city, pickup/return branch, dates, category, transmission, max daily rate, and chauffeur option with real-time overlap-aware availability.
- **Customer Verification**: Secure CNIC & driving license upload (stored outside `static/`), staff approval/rejection with reasons, and automatic self-drive eligibility enforcement (age 21+ and non-expired license).
- **Booking & Concurrency Control**: Pessimistic locking on vehicle rows during booking creation to prevent simultaneous overlapping bookings, itemized price breakdown, and simulated security deposit/refund workflow.
- **Pickup, Return & Invoicing**: Digital pickup inspection & printable rental agreement, return inspection, configurable late/fuel/mileage/damage charges, and printable itemized invoices without altering original booking totals.
- **Fleet & Maintenance**: Vehicle CRUD with safe deactivation for vehicles with booking history, maintenance logging, due-for-service alerts, and automatic exclusion of `UNDER_MAINTENANCE` vehicles from search/booking.
- **Driver Management**: Overlap-free driver assignment to chauffeur bookings and driver trip status updates (`ASSIGNED`, `PICKED_UP`, `IN_PROGRESS`, `COMPLETED`).
- **Notifications, Ratings & Complaints**: Database-backed in-app notifications with unread badge, post-completion rental ratings (1–5 stars), and customer complaint tracking with staff responses.
- **Dashboards & Reports**: Database-driven analytics for all roles, date/branch-filtered reports, and CSV export.

## Technology Stack

- **Backend**: Java 21, Spring Boot, Spring Security, Spring Data JPA / Hibernate, Maven
- **Database**: MySQL 8 (`driveeasy_crfms`), H2 (automated test profile)
- **Frontend**: Thymeleaf, HTML5, CSS3 (Dark Theme), Vanilla JavaScript

## Project Structure

```text
DriveEasyCRFMS/
├── database/setup.sql
├── src/main/java/com/driveeasy/crfms/
│   ├── config/          # SecurityConfig, AdminInitializer
│   ├── controller/      # MVC controllers & GlobalModelAdvice
│   ├── entity/          # 14 JPA entities
│   ├── repository/      # Spring Data JPA repositories
│   └── service/         # Business logic & transaction boundaries
├── src/main/resources/
│   ├── static/css/      # app.css
│   ├── static/js/       # app.js
│   ├── templates/       # Thymeleaf views & fragments
│   └── application.properties
└── src/test/java/       # JUnit 5 & Spring Security MockMvc tests
```

## Environment Variables

Copy `.env.example` to `.env` (never commit `.env` or real credentials):

```bash
export DB_URL="jdbc:mysql://localhost:3306/driveeasy_crfms"
export DB_USERNAME="driveeasy"
export DB_PASSWORD="your_mysql_password"
export APP_ADMIN_EMAIL="admin@driveeasy.local"
export APP_ADMIN_PASSWORD="your_admin_password"
export APP_UPLOAD_DIR="uploads"
```

## Database Setup

1. Ensure MySQL 8 is running and create the database:
   ```bash
   mysql -u root -p < database/setup.sql
   ```
2. On startup, Hibernate (`ddl-auto=update`) automatically creates/updates all tables while preserving existing records.

## How to Run

```bash
mvn spring-boot:run
```

Or build the executable JAR and run:

```bash
mvn clean package
java -jar target/crfms-0.0.1-SNAPSHOT.jar
```

Open `http://localhost:8080` in your browser.

## Main User Roles & Demo Account Setup

| Role | Access Scope | How Created |
| --- | --- | --- |
| `ADMIN` | Full system admin, accounts, branches, reports, CSV | `AdminInitializer` via `APP_ADMIN_EMAIL` / `APP_ADMIN_PASSWORD` or Admin panel |
| `BRANCH_STAFF` | Approve/reject bookings, verify docs, pickup/return, complaints | Created by Admin in `/admin/accounts` |
| `FLEET_MANAGER` | Vehicles, status updates, maintenance records, fleet reports | Created by Admin in `/admin/accounts` |
| `DRIVER` | View assigned trips and update trip status | Created by Admin in `/admin/accounts` |
| `CUSTOMER` | Search, book, upload verification docs, pay deposit, rate, complain | Public `/register` page |

*(For security, no real passwords are stored in this repository. Use your configured environment variables or create test accounts via `/admin/accounts` and `/register`.)*

## Testing Instructions

Run the automated test suite (uses H2 in-memory MySQL-mode database):

```bash
mvn clean test
```

## Screenshots

- Landing Page & Vehicle Search (`/` and `/search`)
- Role Dashboards (`/admin/dashboard`, `/staff/dashboard`, `/fleet/dashboard`, `/driver/dashboard`, `/dashboard`)
- Printable Rental Agreement & Itemized Invoice (`/invoices/agreement/{bookingId}`, `/invoices/{id}`)
=======
# Driveeasy_Car_Rental_System
>>>>>>> f760525353d19b983fc02482ed21cf98dc18f900
