# Hamro Society - Backend
Spring Boot 3.5 / Java 21 / MySQL 8 / Flyway / JWT.

## Run
1. Start MySQL 8. The app creates the `hamro_society` database by itself. It logs in as root / root unless you set `DB_USERNAME` and `DB_PASSWORD`.
2. `mvn spring-boot:run`  (Flyway applies `V1__init_schema.sql`)
3. Swagger UI: http://localhost:8080/swagger-ui.html
   Until the login code is added, Spring shows its own login page: user is `user`, password is printed in the console.

## Structure: package-by-feature
Each module has controller / service / repository / entity / dto.
Shared code is in `common/` (BaseEntity, security, exceptions, algorithms).
