# CampusIQ - Smart Campus Event Management System

CampusIQ is a Spring Boot, Thymeleaf, Bootstrap 5, Spring Security, Spring Data JPA, and MySQL web application for managing campus events.

## Default Admin

- Email: `admin@campusiq.local`
- Password: `Admin@12345`

The app creates this admin automatically the first time it starts if the account does not already exist.

## Run In VS Code

1. Install Java 17, Maven, XAMPP, and the Java Extension Pack for VS Code.
2. Start XAMPP and run MySQL.
3. Open `http://localhost/phpmyadmin`.
4. Create the database by running `database/schema.sql` in phpMyAdmin.
5. Open this folder in VS Code.
6. Confirm `src/main/resources/application.properties` uses your MySQL username and password. The default is XAMPP root with an empty password.
7. Run:

```bash
mvn clean install
mvn spring-boot:run
```

8. Open `http://localhost:8080`.
