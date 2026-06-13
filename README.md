# AttendX

Smart Student Attendance & Analytics Platform — skeleton project.

Prerequisites:

- Java 17
- Maven
- MySQL (or update `spring.datasource` in `application.yml`)

Build & Run (development):

```bash
mvn clean package
java -jar target/attendx-0.1.0.jar
```

Docker (build):

```bash
docker build -t attendx:latest .
docker run -p 8080:8080 attendx:latest
```

This repository is a scaffold. Implement domain entities, services, controllers, tests, and CI.
