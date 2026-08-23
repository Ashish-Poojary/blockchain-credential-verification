# Blockchain Credential Verification

Spring Boot app for issuing student certificates and verifying them with SHA-256 hashes stored in a simple local blockchain. Admins register students and upload certificates. Students and guests can check a hash against the chain to confirm the file is authentic and unchanged.

Copy `config.properties.example` to `config.properties` and set your own MySQL, email, and storage paths. Do not commit `config.properties`. Requires Java 21, Maven, and MySQL.

Run with `mvn spring-boot:run` and open http://localhost:8080.

## Project layout

| Path | Role |
| --- | --- |
| `pom.xml` | Maven / Spring Boot build |
| `config.properties.example` | Template for local secrets and paths |
| `src/main/java/com/studentcertificate/` | App entry, controllers, JPA entity, services (hash, storage, mail, blockchain) |
| `src/main/java/dbconnection/` | JDBC helper used by some JSP pages |
| `src/main/java/mail/` | Legacy SMTP helpers |
| `src/main/java/security/` | Certificate modification checks |
| `src/main/resources/application.properties` | Spring defaults (reads `config.properties` if present) |
| `web/` | JSP pages, CSS, JS (admin, student, guest flows) |
