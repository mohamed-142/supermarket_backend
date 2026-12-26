# Supermarket Management System - Backend

REST API for running a supermarket: sales, stock, suppliers, deliveries, customers, and reports.
This is a personal project and it is still in development.

Frontend: [supermarket_frontend](https://github.com/mohamed-142/supermarket_frontend)

## Features

- Sales with discounts and payment by cash, card, wallet, or InstaPay
- Goods sold by weight, including barcode labels printed by in-store scales
- Cashier sessions (open and close)
- Every stock change is recorded, with supplier deliveries
- Customers, their addresses, and their account balance
- Sales and purchases reports
- Admin and cashier roles, with JWT login
- Error messages in Arabic and English

## Tech

Java 21, Spring Boot 3.4, Spring Security, Spring Data JPA, PostgreSQL, Flyway, JUnit, Testcontainers, Docker

## Run it

You need Java 21, Maven, and Docker.

```bash
# 1. Start the database
docker run -d --name supermarket-db -p 5432:5432 \
  -e POSTGRES_DB=supermarket \
  -e POSTGRES_USER=supermarket \
  -e POSTGRES_PASSWORD=supermarket \
  postgres:16

# 2. Start the API
mvn spring-boot:run
```

The API runs on `http://localhost:8080`, and the API docs are at `http://localhost:8080/swagger-ui/index.html`.

The first run creates an `admin` user for local development (see `DataInitializer.java`).
Before running it anywhere else, change that password and set `JWT_SECRET` and `SPRING_DATASOURCE_PASSWORD`.

## Tests

```bash
mvn test
```

Docker must be running, because the integration tests start a real PostgreSQL database.
