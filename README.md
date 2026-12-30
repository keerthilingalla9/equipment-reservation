# Equipment Reservation System

## Overview

The Equipment Reservation System is a Spring Boot REST API application designed to manage equipment inventory, reservations, maintenance schedules and reservation impact notifications.

The application supports different user roles and helps ensure equipment availability is managed efficiently.

## Features

- **Equipment Management:** Manage equipment pools and individual equipment instances.
- **Reservation Management:** Create, retrieve and cancel equipment reservations.
- **Availability Management:** Check equipment availability for requested time periods.
- **Maintenance Management:** Schedule and manage equipment maintenance windows.
- **Impact Assessment:** Identify reservations potentially affected by maintenance or equipment offboarding.
- **Notifications:** Notify users when their reservations may be affected.
- **Role-Based Access Control:** Separate USER and MANAGER permissions.
- **Asynchronous Event Processing:** Process equipment and maintenance impact events.

## Technology Stack

- Java
- Spring Boot
- Spring Data JPA
- Spring Security
- PostgreSQL
- Maven
- Lombok
- JUnit 5
- Mockito

## Project Structure

```text
com.example.equipment
├── config
├── security
├── user
├── inventory
├── reservation
│   └── dto
├── maintenance
│   └── dto
├── notification
│   └── dto
└── events
```

## Prerequisites

- Java
- Maven
- PostgreSQL

## Database Configuration

Configure the PostgreSQL connection in `application.properties`.

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/equipment_db
spring.datasource.username=YOUR_USERNAME
spring.datasource.password=YOUR_PASSWORD
```

Use your own local database credentials. Do not commit real passwords or secrets.

## Running the Application

Clone the repository:

```bash
git clone https://github.com/keerthilingalla9/equipment-reservation
```

Navigate to the project directory:

```bash
cd equipment-reservation
```

Build the application:

```bash
mvn clean install
```

Run the application:

```bash
mvn spring-boot:run
```

## Testing

Run all tests:

```bash
mvn test
```

## API Documentation

The application uses Swagger UI (OpenAPI) to document and test its REST API.

Once the application is running, access Swagger UI at:

http://localhost:8081/swagger-ui/index.html

The OpenAPI specification is available at:

http://localhost:8081/v3/api-docs

Swagger UI allows users to explore available endpoints, view request and response schemas, and execute API requests.

## Security

The application uses Spring Security with role-based access control.

- USER: Access permitted user operations.
- MANAGER: Access permitted management operations, including maintenance and inventory management.

## Future Improvements

- Expand automated unit and integration test coverage.
- Improve API documentation.
- Enhance reservation reporting and monitoring.
