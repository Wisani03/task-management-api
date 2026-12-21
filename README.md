
# Task Management REST API

A RESTful Task Management API built with Java and Spring Boot. The application provides secure user authentication, task management, user profile management, and administrator functionality using JWT-based authentication and role-based authorization.

## Overview

The Task Management REST API allows users to register, authenticate, manage personal tasks, and update their account information.

It also provides administrators with access to user management and dashboard statistics.

The application follows a layered architecture, separating controllers, services, repositories, entities, security, and data transfer objects (DTOs).

## Technologies Used

- Java 23
- Spring Boot 4.2.0
- Spring Web
- Spring Data JPA
- Spring Security
- JSON Web Tokens (JWT)
- MariaDB
- Hibernate ORM
- Maven
- Bean Validation
- Bruno (API testing)
- IntelliJ IDEA

## Features

### Authentication and Security
- User registration.
- User login and authentication.
- JWT token generation and validation.
- BCrypt password hashing.
- Stateless authentication.
- Role-based access control.
- Protected API endpoints.
- Unauthorized and forbidden access handling.

### Task Management
- Create tasks.
- Retrieve all personal tasks.
- Retrieve individual tasks.
- Update existing tasks.
- Delete tasks.
- Filter tasks by status and priority.
- Associate tasks with authenticated users.

### User Account Management
- Retrieve personal profile.
- Update profile information.
- Change password.
- Validate current password.
- Confirm new password.
- Prevent reuse of the current password.

### Administrator Functionality
- Access administrator dashboard statistics.
- View registered users.
- Retrieve individual user information.
- Restrict administrator endpoints to ADMIN users.

### Validation and Error Handling
- Request validation using Jakarta Bean Validation.
- Centralised exception handling.
- Structured JSON error responses.
- Appropriate HTTP status codes.

## User Roles

| Role | Permissions |
|---|---|
| USER | Manage personal tasks and account profile |
| ADMIN | Access administrator dashboard and user management endpoints |

New registrations are automatically assigned the USER role. Administrator access is restricted to authorised accounts.

## Project Structure

```text
src/main/java/com/wimab/taskmanagement/
│
├── controller/
│   ├── AdminController.java
│   ├── AuthController.java
│   ├── TaskController.java
│   └── UserController.java
│
├── dto/
├── entity/
├── exception/
├── repository/
├── security/
├── service/
│
└── TaskmanagementApplication.java

src/main/resources/
└── application.properties
```

## API Endpoints

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register a new user |
| POST | `/api/auth/login` | Authenticate and receive JWT |

### Tasks

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/tasks` | Create a task |
| GET | `/api/tasks` | Retrieve personal tasks |
| GET | `/api/tasks/{id}` | Retrieve a specific task |
| PUT | `/api/tasks/{id}` | Update a task |
| DELETE | `/api/tasks/{id}` | Delete a task |

Task filtering supports optional query parameters:

```http
GET /api/tasks?status=IN_PROGRESS&priority=HIGH
```

### User Profile

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/users/me` | Retrieve personal profile |
| PUT | `/api/users/me` | Update personal profile |
| PUT | `/api/users/me/password` | Change password |

### Administrator

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/admin/dashboard/stats` | Retrieve dashboard statistics |
| GET | `/api/admin/users` | Retrieve registered users |
| GET | `/api/admin/users/{id}` | Retrieve a specific user |

Protected endpoints require a valid JWT access token.

## Database Configuration

The application uses MariaDB as its relational database and Spring Data JPA for database operations.

Create a database:

```sql
CREATE DATABASE task_management_rest_api_db;
```

Configure the database connection in `application.properties`:

```properties
spring.datasource.url=jdbc:mariadb://127.0.0.1:3306/task_management_rest_api_db
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=org.mariadb.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

app.jwt.secret=${JWT_SECRET}
```

Set the following environment variables before running the application:

- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`

Never commit actual passwords, JWT secrets, or other credentials to GitHub.

## Running the Application

### Prerequisites

- JDK 23
- Maven
- MariaDB
- IntelliJ IDEA or another Java IDE

### Steps

1. Clone the repository:

```bash
git clone https://github.com/Wisani03/task-management-api.git
```

2. Open the project in your IDE.

3. Create the MariaDB database.

4. Configure the required environment variables.

5. Run the application:

```bash
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

The application runs on:

```text
http://localhost:8080
```

## Authentication Flow

1. A user registers an account.
2. The user logs in using their email and password.
3. Spring Security authenticates the credentials.
4. The application generates a signed JWT.
5. The client includes the token in subsequent requests.

Example authorization header:

```http
Authorization: Bearer YOUR_JWT_TOKEN
```

The JWT authentication filter validates incoming tokens and establishes the authenticated user's security context.

## Testing

The API has been tested using Bruno, including:

- User registration and login.
- JWT authentication.
- Task CRUD operations.
- Task filtering.
- User-specific task access.
- Profile updates and password changes.
- Administrator authorization.
- Request validation.
- Unauthorized and forbidden requests.
- Invalid JWT handling.

## Future Improvements

- Refresh token implementation.
- Token revocation and logout.
- Account deletion.
- API documentation using Swagger/OpenAPI.
- Automated unit and integration tests.
- Frontend integration.
- Deployment to a cloud hosting platform.
- Database migration management using Flyway or Liquibase.

## Author

**Wisani Mabunda**

Diploma in ICT (Application Development) graduate, with an interest in software engineering, backend development, and building practical software solutions.

GitHub: https://github.com/Wisani03

LinkedIn: https://www.linkedin.com/in/wisani-mabunda-4b4964324/

---

*Developed as a practical backend development project to strengthen skills in Java, Spring Boot, REST API development, database integration, and application security.*

---

## Announcement Management

The API includes an announcement management module that allows administrators to create, update, publish, archive and restore announcements.

### Announcement Features

- Create draft and published announcements.
- Retrieve all announcements as an administrator.
- Retrieve published announcements as an authenticated user.
- Update announcement titles and messages.
- Archive announcements without permanently deleting them.
- Restore archived announcements.
- Automatically track creation and modification timestamps.
- Enforce valid announcement lifecycle transitions.

### Announcement Statuses

| Status | Description |
|---|---|
| DRAFT | Saved but hidden from ordinary users. |
| PUBLISHED | Visible to authenticated users. |
| ARCHIVED | Retained for historical purposes but hidden from the user feed. |

### Announcement API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/admin/announcements` | Create announcement |
| GET | `/api/admin/announcements` | Retrieve all announcements |
| GET | `/api/admin/announcements/{id}` | Retrieve announcement by ID |
| PUT | `/api/admin/announcements/{id}` | Update announcement content |
| PATCH | `/api/admin/announcements/{id}/archive` | Archive announcement |
| PATCH | `/api/admin/announcements/{id}/restore` | Restore archived announcement |
| GET | `/api/announcements` | Retrieve published announcements |

### Announcement Business Rules

- Announcements can only be created as DRAFT or PUBLISHED.
- Updating an announcement changes its title and message without changing its status.
- Archiving and restoring are performed through dedicated endpoints.
- An already archived announcement cannot be archived again.
- Only archived announcements can be restored.
- Updating an archived announcement does not automatically publish it.
- Permanent deletion of announcements is not supported.

### Announcement Testing

The following functionality has been successfully tested using Bruno:

- Announcement creation and validation.
- Administrator and ordinary-user visibility.
- Draft and archived announcement filtering.
- Announcement content updates.
- Archive and restore operations.
- Invalid lifecycle transition handling.
- Automatic timestamp updates.

