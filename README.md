<p align="center">
  <a href="https://terana-palihawadana.github.io/uniconnect-helpdesk/">
    <img src="docs/images/logo.svg" alt="UniConnect Helpdesk" width="160" />
  </a>
</p>

<h1 align="center">UniConnect Helpdesk</h1>

<p align="center">
  A university helpdesk for student support tickets, staff conversations, consultation sessions, and feedback.
</p>

<p align="center">
  <a href="#features">Features</a> ·
  <a href="#stack">Stack</a> ·
  <a href="#quick-start">Quick start</a> ·
  <a href="#configuration">Configuration</a> ·
  <a href="#usage">Usage</a> ·
  <a href="#team">Team</a> ·
  <a href="#contributing">Contributing</a>
</p>

<p align="center">
  <img alt="java" src="https://img.shields.io/badge/java-24-ED8B00?style=flat" />
  <img alt="backend" src="https://img.shields.io/badge/backend-Spring%20Boot%203.5-6DB33F?style=flat" />
  <img alt="views" src="https://img.shields.io/badge/views-Thymeleaf-005F0F?style=flat" />
  <img alt="ui" src="https://img.shields.io/badge/ui-Bootstrap%205-7952B3?style=flat" />
  <img alt="database" src="https://img.shields.io/badge/database-SQL%20Server-CC2927?style=flat" />
</p>

---

## Overview

UniConnect Helpdesk is a web application for handling student support requests at a university. Students raise tickets, track their progress, and talk to staff in a conversation thread. Support staff answer IT and administration tickets, and academic staff answer academic tickets and accept consultation requests. Both keep private internal notes. Admins manage users, oversee every ticket and conversation, and review student feedback. Unclaimed tickets are assigned to someone on the right team automatically.

## Features

- Public landing page that explains the service
- One sign-in page for students, staff and admins; each role lands on its own dashboard
- Tickets go to the right team by category: support staff or academic staff
- Ticket submission with categories, priorities, and file attachments (images, PDF, and Word documents up to 5MB)
- Ticket tracking with status filters and personal notes for students
- Tables list the newest first, with search, filters, and sortable column headings
- Conversation threads between students and assigned staff, with attachments
- Unread reply counts, and a "read" mark once the other person has opened a reply
- Staff can edit (within 15 minutes) or delete (within 1 hour) their own replies until the student has read them
- A student reply reopens a resolved ticket
- System notes in the conversation for claims, resolutions, reopened tickets, and every reply edit or deletion
- Private internal notes for the assigned staff member
- Attachments open only for the student who owns the ticket, the team that handles it, and admins
- Full ticket history: replies, edits, deletions, assignments, and status changes
- Ticket assignment with the Strategy Pattern (manual or round-robin), plus automatic assignment of tickets left unclaimed for 24 hours
- Consultation booking: students request, academic staff accept or reject
- Star ratings and comments on resolved tickets, with an admin feedback dashboard
- Admin user management (create, update roles, delete) and ticket oversight
- When a staff account is deleted, their replies and notes stay under "Former staff member" and their unfinished tickets return to the queue
- Uploaded files are kept in a local folder, or in an S3-compatible bucket if one is configured
- BCrypt password hashing, CSRF protection, and role-based access control with Spring Security

## Stack

| Layer | Technologies |
|-------|----------------|
| Backend | Java 24, Spring Boot 3.5, Spring MVC, Spring Security, Spring Data JPA (Hibernate) |
| Views | Thymeleaf, Bootstrap 5, Font Awesome 6 |
| Database | Microsoft SQL Server |
| File storage | Local `uploads/` folder by default; optional S3-compatible bucket (AWS SDK) |
| Build | Maven (wrapper included), Lombok |
| Deployment | Docker, Render, Azure SQL Database (serverless), Cloudflare R2 |
| Tests | JUnit 5, Spring Boot Test, Spring Security Test |

## Prerequisites

- Git
- JDK 24
- Microsoft SQL Server (Express or Developer edition is fine) with SQL Server authentication enabled
- `sqlcmd` or SQL Server Management Studio (to create the database)

Maven does not need to be installed; the project uses the Maven wrapper (`mvnw`).

## Quick start

### 1. Clone the repository

```bash
git clone https://github.com/terana-palihawadana/uniconnect-helpdesk.git
cd uniconnect-helpdesk
```

### 2. Create the database

```bash
sqlcmd -S localhost -U sa -C -Q "CREATE DATABASE uniconnect_db"
```

The tables are created automatically on first run.

### 3. Create your local config file

```bash
# Windows
copy src\main\resources\application-local.properties.example src\main\resources\application-local.properties

# macOS / Linux
cp src/main/resources/application-local.properties.example src/main/resources/application-local.properties
```

Fill in your SQL Server username and password, and the details for the first admin account (see [Configuration](#configuration)). Do not commit `application-local.properties`.

### 4. Run the application

```bash
# Windows
mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

| Local page | URL |
|------------|-----|
| Home | http://localhost:8080 |
| Sign in (every role) | http://localhost:8080/login |
| Register | http://localhost:8080/register |

### 5. Create accounts

On first start with an empty database, the app creates an admin account from the `app.admin.*` values in your local config file. Sign in with it at the sign-in page; each role lands on its own dashboard.

Students register themselves. Staff accounts are created by an admin. Create at least one support staff and one academic staff account, so every type of ticket has someone to answer it:

| Role | How the account is created |
|------|----------------------------|
| Student | http://localhost:8080/register |
| Support staff, academic staff | Created by an admin from **Admin dashboard → Users** |
| Admin | First admin from config; more admins from **Admin dashboard → Users** |

After signing in, each user is sent to the dashboard for their role.

## Configuration

| Setting | Where | Default |
|---------|-------|---------|
| Database URL | `src/main/resources/application.properties` | `jdbc:sqlserver://localhost:1433;databaseName=uniconnect_db` |
| Database username | `application-local.properties` or `DB_USERNAME` env variable | `sa` |
| Database password | `application-local.properties` or `DB_PASSWORD` env variable | none (required) |
| First admin account | `app.admin.username`, `app.admin.password`, `app.admin.email` in `application-local.properties`, or `ADMIN_USERNAME`, `ADMIN_PASSWORD`, `ADMIN_EMAIL` env variables | none; used only when no admin exists |
| Uploaded files | `app.storage.*` in `application-local.properties` | `uploads/` folder |
| Server port | `application.properties` | `8080` |

Credentials can come from either the local file or environment variables:

```bash
# Windows (PowerShell)
$env:DB_PASSWORD="your_password"

# macOS / Linux
export DB_PASSWORD=your_password
```

### Uploaded files

By default, attachments are stored in an `uploads/` folder in the project directory. It is created at runtime and ignored by Git, and needs no setup.

To use a bucket instead, add these lines to `application-local.properties` and restart the app:

```properties
app.storage.bucket=your-bucket-name
app.storage.endpoint=https://<account-id>.r2.cloudflarestorage.com
app.storage.access-key=your_access_key
app.storage.secret-key=your_secret_key
```

Any S3-compatible bucket works, such as Cloudflare R2, AWS S3 or Backblaze B2. For AWS S3, leave out the endpoint and set `app.storage.region`. Keep the bucket private: files are only sent through the app, which checks who may open them.

Files are not copied when you switch, so attachments saved in one place do not open while the app uses the other.

### Production settings

Set `SPRING_PROFILES_ACTIVE=prod` to use `application-prod.properties`. It turns off SQL and debug logging, sends session cookies over HTTPS only, and reads its settings from environment variables. A bucket is required here, because many hosts erase local files when the app restarts:

| Variable | Required | Purpose |
|----------|----------|---------|
| `DB_URL` | Yes | JDBC URL, e.g. `jdbc:sqlserver://<server>.database.windows.net:1433;database=uniconnect_db;encrypt=true;loginTimeout=60` |
| `DB_USERNAME`, `DB_PASSWORD` | Yes | Database login |
| `STORAGE_BUCKET` | Yes | Name of the bucket for uploaded files |
| `STORAGE_ACCESS_KEY`, `STORAGE_SECRET_KEY` | Yes | Bucket access key, with permission to read, write and delete files |
| `STORAGE_ENDPOINT` | Except on AWS S3 | The provider's S3 address, e.g. `https://<account-id>.r2.cloudflarestorage.com` |
| `STORAGE_REGION` | Depends on the provider | Bucket region, e.g. `eu-west-1` on AWS (default `auto`, which suits Cloudflare R2) |
| `ADMIN_USERNAME`, `ADMIN_PASSWORD`, `ADMIN_EMAIL` | First start | First admin account |
| `PORT` | No | Server port (default `8080`) |
| `DDL_AUTO` | First deploy, and deploys that change tables | Set to `update` so Hibernate creates or changes the tables, then remove it. The default `none` skips the table check for a faster start |

Build and run the packaged application:

```bash
./mvnw clean package
java -jar target/helpdesk-0.0.1-SNAPSHOT.jar
```

### Docker

The `Dockerfile` builds the application and runs it with the `prod` profile. It keeps Java within 512 MB of memory. Pass the variables above in a file:

```bash
docker build -t uniconnect-helpdesk .
docker run --env-file prod.env -p 8080:8080 uniconnect-helpdesk
```

## Usage

### Architecture

The application is a single Spring Boot service that renders server-side pages. Controllers handle requests per role, services hold the business logic, and repositories talk to SQL Server through JPA.

```text
Browser ──► Spring Security ──► Controllers ──► Services ──► Repositories ──► SQL Server
                                     │              │
                                     ▼              └──► Assignment strategies (manual / round-robin)
                              Thymeleaf views
```

### Roles

| Role | What they can do |
|------|------------------|
| Student | Submit, edit, and track tickets; reply in conversations; keep personal notes; book consultations; leave feedback |
| Support staff | Claim and resolve IT and administration tickets; reply to students; keep internal notes; view ticket history |
| Academic staff | The same for academic tickets; accept or reject consultation requests |
| Admin | Manage users and roles; view, inspect, and delete any ticket; read conversations and history; review and delete feedback |

### Ticket lifecycle

```text
OPEN ──► IN_PROGRESS ──► RESOLVED
     │        ▲               │
     │        └───────────────┘  student replies again
     └─ claimed by staff, or auto-assigned after 24 hours
```

## Testing

```bash
# Windows
mvnw.cmd test

# macOS / Linux
./mvnw test
```

| Test class | Covers |
|------------|--------|
| `AssignmentStrategyTest` | Strategy Pattern context, round-robin rotation, manual assignment |
| `AssignmentServiceTest` | Tickets only go to the right team, and return to the queue when someone leaves |
| `SignInTest` | Every role signs in on the same page and lands on its own dashboard; a wrong password shows one general message |
| `ReplyPermissionTest` | Reply edit (15 minutes) and delete (1 hour) rules, and locking once read |
| `ReplyServiceTest` | A student reply reopens a resolved ticket, and blank or too long replies are rejected |
| `RegisterControllerTest` | Public registration, including blocking staff and admin sign-up |
| `AdminControllerTest` | Admins creating academic staff accounts |
| `LandingPageTest` | Public landing page, and dashboard links for signed-in users |
| `StaffTicketsPageTest` | The staff queue only shows the team's tickets and keeps the chosen filters |
| `TicketPrivacyTest` | Who can open attachments, conversations, and ticket history, and who can reply |
| `TicketServiceTest` | New tickets only accept the fields on the form, and blank or too long ones are rejected |
| `FormTextTest` | Required text and length limits on forms |
| `StorageConfigTest` | Saving, opening and deleting files in a bucket and in the local folder |
| `FileUploadsTest` | Allowed file types, the 5MB limit, and unique file names |
| `AdminAccountInitializerTest` | Creating the first admin account from config |
| `AdminFeedbackTest` | Ratings are shown out of five stars |
| `DeletedAccountTest` | What stays and what is removed when an admin deletes an account |
| `UniconnectHelpdeskApplicationTests` | The full application context starts |

`UniconnectHelpdeskApplicationTests` starts the whole application, so it needs the database configured as in [Quick start](#quick-start). The other tests run without it; `DeletedAccountTest` uses a temporary in-memory database.

## Team

Developed as a 2nd-year Software Engineering group project (2025-Y2-S1-MLB-B6G2-10).

| Member | Module |
|--------|--------|
| Palihawadana T. S. | Staff support and ticket assignment |
| Uddeepana K. B. T. | Ticket tracking |
| Perera M. U. E. | Admin monitoring and user management |
| Ratnayake D. D. S. N. | Ticket submission and ticket management |
| Kavindi P. P. | Session booking |
| Amarapathi A. M. P. D. | Student feedback management |

## Contributing

1. Branch from `master` for each change.
2. Match existing project structure and coding patterns.
3. Keep secrets out of version control; put credentials in `application-local.properties`, never in `application.properties`.
4. Run the application and the tests before opening a pull request.
5. Describe the change and how it was verified.
