# Blockchain Credential Verification

Spring Boot web application for issuing academic certificates and checking whether a PDF has been altered after issuance. Certificate PDFs are hashed with SHA-256 and recorded in an append-only JSON hash chain backed by MySQL and Spring Security.

## How the Process Works

1. Admin login and student setup
   An admin signs in at `/adminlogin.jsp` (`POST /login/admin`) using credentials from the `admin` table. From `/registerstudent.jsp`, the admin creates a student record (USN, name, mobile, email, optional photo). The backend generates an initial password, hashes it with BCrypt before saving to MySQL, and emails the login details to the student.

2. Certificate upload and hashing
   From `/uploadcertificate.jsp`, the admin uploads the student's PDF certificate. `HashService` saves the PDF to the configured certificate folder, renders page 1 as a `.jpg` preview with PDFBox, and computes the lowercase SHA-256 digest (`chash`).

3. Appending a block to the chain
   When the admin saves the hash (`POST /savehash` or `/api/savehash`), `BlockchainService` creates a new block in `userlogs.json` containing:
   - `usn`
   - `chash` (certificate SHA-256)
   - `previoushash` (`"0"` for the first block, otherwise the previous block's `hash`)
   - `timestamp`
   - `hash` (SHA-256 of `previoushash|usn|chash|timestamp`)

   Existing blocks are never rewritten or recomputed.

4. Verification and tamper detection
   - Students sign in at `/studentlogin.jsp`, inspect their stored hash (`/studentviewhash.jsp`), and validate or download their certificate (`/downloadcertificate.jsp`).
   - Guests (employers/verifiers) open `/guest.jsp`, enter a USN and certificate hash (`POST /guestvalidatehash`), and either get access to the matching certificate preview/PDF or a tamper warning if hashes differ. `CertificateModificationDetector` compares stored vs submitted/file hashes to surface modification details.
   - Admins can check ledger integrity anytime from `/blockchaininfo.jsp` or `/viewhash.jsp` using the **Verify Chain** button (`POST /blockchain/verify` or `GET /api/blockchain/verify`), which walks every block and flags broken `previoushash` links or altered block payloads.

## Tech Stack

- Java 21, Spring Boot 3.5.16
- Spring Security (BCrypt password encoding, `ADMIN` and `STUDENT` roles, CSRF protection on JSP forms)
- Spring Data JPA with MySQL (`H2` in-memory for tests)
- Apache PDFBox 2.0.30 (PDF to JPG preview rendering)
- Spring Mail (Gmail SMTP)
- JSP / JSTL + Bootstrap

## Local Setup

Requirements: Java 21, Maven, and MySQL 8+.

1. Create the MySQL tables and add an admin user:
   ```sql
   SOURCE database/schema.sql;
   ```
   Insert at least one row into `admin` (`emailid`, `pwd`). Any plain-text password inserted manually will be converted to a BCrypt hash automatically on app startup (`AppStartupRunner`).

2. Copy the example config file and fill in your local database, Gmail SMTP, and folder paths:
   ```bash
   cp config.properties.example config.properties
   ```
   Never commit `config.properties` (it is listed in `.gitignore`).

3. Run the application:
   ```bash
   mvn spring-boot:run
   ```
   Open http://localhost:8080 in a browser.

## Main Routes and Roles

| Path | Access | Purpose |
| --- | --- | --- |
| `/`, `/guest.jsp`, `/guestvalidatehash` | Public | Landing page and guest certificate verification |
| `/adminlogin.jsp`, `/login/admin` | Public | Admin login |
| `/studentlogin.jsp`, `/login/student` | Public | Student login |
| `/adminpage.jsp`, `/registerstudent.jsp`, `/uploadcertificate.jsp` | `ADMIN` | Student registration and certificate upload |
| `/blockchaininfo.jsp`, `/viewhash.jsp`, `/blockchain/verify` | `ADMIN` | Ledger view and full chain verification |
| `/studentpage.jsp`, `/downloadcertificate.jsp`, `/studentviewhash.jsp` | `STUDENT` | Student dashboard, certificate validation, and download |
| `/api/student/{usn}` | `ADMIN` or owning `STUDENT` | Returns `StudentDto` (password excluded) |
| `/api/register`, `/api/savehash` | `ADMIN` | REST registration and hash append endpoints |
| `/api/validatehash` | Public | Hash comparison endpoint |
| `/api/blockchain/verify` | Authenticated | JSON chain validation result |

## Running Tests

Tests run against an in-memory H2 database, mocked mail sender, and temporary directories so local MySQL data and `userlogs.json` stay untouched:

```bash
mvn test
```

## Project Layout

```text
├── config.properties.example
├── database/schema.sql
├── pom.xml
├── src/main/java/com/studentcertificate/
│   ├── config/          # AppStartupRunner (startup BCrypt upgrade + checks), WebConfig
│   ├── controller/      # AuthController, PortalController, LegacyJspController, CertificateController
│   ├── dto/             # StudentDto (excludes password)
│   ├── entity/          # Admin, Student JPA entities
│   ├── repository/      # AdminRepository, StudentRepository
│   ├── security/        # SecurityConfig, PortalUserDetailsService, CsrfControllerAdvice, CertificateModificationDetector
│   └── service/         # BlockchainService, HashService, StorageService, MailService, BlockchainSocketServer
├── src/main/resources/application.properties
├── src/test/java/com/studentcertificate/
└── web/
    ├── WEB-INF/jsp/     # Protected JSP views
    └── css/, js/, images/, fonts/
```
