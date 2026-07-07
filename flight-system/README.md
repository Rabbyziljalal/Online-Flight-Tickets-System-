# Online Flight Tickets System

A Java 17 Spring Boot 3.2.x web application for searching flights, reserving seats, booking tickets, and checking in.

## Tech Stack
- Java 17
- Spring Boot 3.2.x
- Spring Security
- Spring Data JPA + Hibernate
- MySQL 8
- Thymeleaf
- HTML5, CSS3, Vanilla JavaScript
- Maven

## Prerequisites
- Java 17
- Maven 3.9+
- MySQL 8

## Database Setup
Create a database named `flight_system`:

```sql
CREATE DATABASE flight_system;
```

Update the credentials in `src/main/resources/application.properties` if your MySQL username or password differs.

## Run Locally
From the project root:

```bash
mvn spring-boot:run
```

Open the app at `http://localhost:8080`.

## Demo Account
- Email: demo@flight.com
- Password: password

## GitHub Deployment
1. Initialize a Git repository and commit the project.
2. Push to GitHub:

```bash
git init
git add .
git commit -m "Initial commit"
git branch -M main
git remote add origin <your-repo-url>
git push -u origin main
```

## Notes
- Database tables are created from `schema.sql`.
- Seed data is loaded from `data.sql`.
