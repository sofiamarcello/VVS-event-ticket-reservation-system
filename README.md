# Online Event Ticket Reservation System

## Project Overview
This is a Java-based online event ticket reservation system that allows users to search, reserve, and track event tickets. The system supports multiple event types and ticket categories, with features for both firms and users.

## Features
- **Firm Operations**
  - Create new events with details (name, date, location)
  - Define ticket categories (VIP, Regular)
  - Set prices per category
  - Manage ticket availability

- **User Operations**
  - Search tickets by time interval
  - View event details (date, location, prices, availability)
  - Make reservations (with or without account)
  - Track reservations using unique numbers
  - View reservation history (for registered users).
  

- **Data Persistence**
  - All data is stored persistently using files
  - Supports users, events, and reservations data

## Screenshots
- Make reservations (without account)
<img width="769" alt="Screenshot 2025-05-19 at 13 06 54" src="https://github.com/user-attachments/assets/aa691302-cd5f-4f71-b3a6-6cb3c625755d" />
</br>
-  View reservation history (for registered user)
<img width="757" alt="Screenshot 2025-05-19 at 13 06 22" src="https://github.com/user-attachments/assets/b7780a43-8af6-48c9-9184-64f5bfddd1ab" />

## Class Diagram
```mermaid
classDiagram
    class User {
        -String userId
        -String username
        -String password
        -List~Reservation~ reservations
        +register()
        +login()
        +searchEvents()
        +makeReservation()
        +viewReservations()
    }

    class Event {
        -String eventId
        -String name
        -DateTime date
        -String location
        -EventType type
        -List~TicketCategory~ categories
        +createEvent()
        +updateEvent()
        +getAvailableTickets()
    }

    class TicketCategory {
        -String categoryId
        -String name
        -double price
        -int availableTickets
        +updatePrice()
        +updateAvailability()
    }

    class Reservation {
        -String reservationId
        -Event event
        -TicketCategory category
        -int quantity
        -DateTime reservationDate
        -String status
        +generateReservationNumber()
        +cancelReservation()
    }

    class EventType {
        <<enumeration>>
        CONCERT
        SPORTS
        THEATRE
    }

    class Firm {
        -String firmId
        -String name
        -List~Event~ events
        +createEvent()
        +manageEvents()
    }

    class DataManager {
        +saveData()
        +loadData()
        +updateData()
    }

    User "1" -- "*" Reservation
    Event "1" -- "*" TicketCategory
    Event -- EventType
    Firm "1" -- "*" Event
    Reservation "1" -- "1" Event
    Reservation -- TicketCategory
```

## Project Structure
```text
src/
  pom.xml
  checkstyle.xml
  module-info.java
  com/ticketsystem/                 production code
test/
  com/ticketsystem/                 all test sources
    api/
    architecture/
    integration/
    model/
    repository/
    service/
    support/
```

The project is a single Maven module. Its Maven descriptor is `src/pom.xml`,
the production source root is `src/`, and `test/` is the test source root.

## Running Tests and Static Checks

- `mvn -f src/pom.xml clean verify` runs unit and integration tests and generates the JaCoCo report.
- `mvn -f src/pom.xml -Parchitecture-audit test` runs only the ArchUnit architecture audit. Its
  known rule violations are reported separately from the regular test suite.
- `mvn -f src/pom.xml checkstyle:checkstyle` generates the Checkstyle report.

## Performance Tests
The unit test for `Event` and the service integration test for `EventService` use JETM to
measure available-ticket lookup with 10,000 ticket categories. The system workflow tests
measure 1,000 reservation creations and 1,000 reservation/cancellation cycles. Each operation
must complete in under one second; test data setup is excluded from the measurement. The
system workflow tests use in-memory repositories, so they do not measure PostgreSQL or the
console interface.

## Coverage Analysis
Run `mvn -f src/pom.xml clean verify` to execute the tests and generate the JaCoCo report. The HTML report
is written to `src/target/site/jacoco/index.html`, and the XML report to `src/target/site/jacoco/jacoco.xml`.

## Getting Started
1. Clone the repository
2. Open the project in Eclipse
3. Build and run the application

## Dependencies
- Java 21 or higher
- Eclipse IDE 
