# Brick Kiln Management System

A production-ready web application for managing brick manufacturing and sales business operations.

## Technology Stack

### Backend
- **Java**: 21
- **Spring Boot**: 3.3.4
- **Spring Security**: JWT-based authentication
- **Database**: PostgreSQL (production), H2 (tests)
- **Flyway**: Database migrations
- **Lombok**: Reduce boilerplate code
- **OpenAPI/Swagger**: API documentation

### Architecture
- **Pattern**: Modular monolith (ready for microservices)
- **Security**: Role-based access control with fine-grained entitlements
- **API**: RESTful with consistent response envelopes
- **Testing**: JUnit 5, Mockito, Spring Boot Test

---

## Prerequisites

- **Java 21** or higher
- **PostgreSQL 16+** running locally (or use Docker Compose)
- **Maven** (included via Maven Wrapper)

---

## Quick Start

### 1. Database Setup

#### Option A: Using Docker Compose
```bash
docker-compose up -d
```

#### Option B: Manual PostgreSQL Setup
```sql
CREATE DATABASE brick_kiln_db;
CREATE USER postgres WITH PASSWORD 'postgres';
GRANT ALL PRIVILEGES ON DATABASE brick_kiln_db TO postgres;
```

### 2. Environment Variables

Create a `.env` file or set environment variables:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/brick_kiln_db
export DB_USERNAME=postgres
export DB_PASSWORD=postgres
export JWT_SECRET=your-very-secure-secret-key-minimum-256-bits-for-hs256-algorithm
export JWT_EXPIRATION=86400000
```

**Important**: The default JWT_SECRET in `application.yml` is for development only. Always use a secure secret in production.

### 3. Build and Run

```bash
# Compile the project
./mvnw clean compile

# Run tests
./mvnw test

# Package the application
./mvnw package

# Run the application
./mvnw spring-boot:run

# Or run the JAR
java -jar target/brick-kiln-management-1.0.0-SNAPSHOT.jar
```

The application will start on `http://localhost:8080`.

---

## Bootstrap Admin Account

On the **first application startup**, if no employees exist in the database, the system automatically creates:

1. **Admin Employee**: `EMP-ADMIN-001` (System Administrator)
2. **All System Entitlements**: Seeded from `EntitlementConstants`
3. **ADMIN Role**: With all entitlements assigned
4. **Admin User Account**: Username `admin` with a randomly generated secure password

**Initial credentials will be printed to the console:**

```
================================================================================
               BRICK KILN MANAGEMENT - INITIAL ADMIN CREDENTIALS
================================================================================
  A new bootstrap Administrator account has been provisioned:
  Employee Code : EMP-ADMIN-001
  Username      : admin
  Password      : <randomly-generated-12-char-password>
  Role          : ROLE_ADMIN (Full Entitlements)
  IMPORTANT     : Please change this password after your first login.
================================================================================
```

**⚠️ Save these credentials immediately. Change the password after first login.**

---

## API Documentation

Once the application is running, access the interactive API documentation:

**Swagger UI**: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

**OpenAPI JSON**: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

---

## API Endpoints (Phase 1)

### Authentication
- `POST /api/auth/login` - Authenticate and receive JWT token
- `GET /api/auth/me` - Get current user profile

### Employee Management
- `POST /api/employees` - Create employee
- `GET /api/employees` - List/search employees (paginated)
- `GET /api/employees/{id}` - Get employee by ID
- `PUT /api/employees/{id}` - Update employee
- `PATCH /api/employees/{id}/activate` - Activate employee
- `PATCH /api/employees/{id}/deactivate` - Deactivate employee
- `GET /api/employees/{id}/skills` - Get employee skills
- `POST /api/employees/{id}/skills` - Add employee skills

### User Account Management
- `POST /api/users` - Create user account
- `GET /api/users` - List all users
- `GET /api/users/{id}` - Get user by ID
- `PATCH /api/users/{id}/enable` - Enable user
- `PATCH /api/users/{id}/disable` - Disable user
- `POST /api/users/{id}/roles` - Assign roles to user

### Role Management
- `GET /api/roles` - List all roles
- `POST /api/roles` - Create role
- `GET /api/roles/{id}` - Get role by ID
- `PUT /api/roles/{id}` - Update role
- `POST /api/roles/{id}/entitlements` - Assign entitlements to role

### Entitlement Catalog
- `GET /api/entitlements` - List all entitlements
- `GET /api/entitlements?module=EMPLOYEE` - Filter by module

---

## Authentication Flow

### 1. Login

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "<your-bootstrap-password>"
  }'
```

**Response:**
```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "userId": 1,
    "username": "admin",
    "employeeId": 1,
    "employeeName": "System Administrator",
    "employeeCode": "EMP-ADMIN-001",
    "roles": ["ROLE_ADMIN"],
    "entitlements": ["EMPLOYEE_CREATE", "EMPLOYEE_VIEW", ...]
  },
  "timestamp": "2026-09-26T16:20:00"
}
```

### 2. Use Token in Requests

```bash
curl -X GET http://localhost:8080/api/employees \
  -H "Authorization: Bearer <your-jwt-token>"
```

---

## Database Schema

### Tables (Phase 1)
- `employees` - Employee master data
- `employee_skills` - Employee skills/responsibilities
- `roles` - Role definitions
- `entitlements` - System permission codes
- `role_entitlements` - Role-to-entitlement mapping
- `user_accounts` - Login credentials
- `user_account_roles` - User-to-role mapping

All tables include audit fields: `created_at`, `updated_at`, `created_by`, `updated_by`.

---

## Security Model

### Hierarchy
```
Employee (1) ─── (0..1) UserAccount
                         │
                         │ M:N
                         ▼
                       Role
                         │
                         │ M:N
                         ▼
                    Entitlement
```

**Admin is also an employee**: Every user account must be linked to an employee record.

### Entitlements
Fine-grained permissions enforced via `@PreAuthorize("hasAuthority('ENTITLEMENT_CODE')")`:

**Employee Module**: `EMPLOYEE_CREATE`, `EMPLOYEE_VIEW`, `EMPLOYEE_UPDATE`, `EMPLOYEE_DELETE`

**User Module**: `USER_CREATE`, `USER_VIEW`, `USER_UPDATE`

**Role Module**: `ROLE_MANAGE`

*(More modules in future phases)*

---

## Testing

```bash
# Run all tests
./mvnw test

# Run specific test class
./mvnw test -Dtest=EmployeeServiceTest

# Run with coverage
./mvnw test jacoco:report
```

Tests use **H2 in-memory database** with separate `application-test.yml` configuration.

---

## Project Structure

```
src/
├── main/
│   ├── java/com/brickkiln/management/
│   │   ├── BrickKilnManagementApplication.java
│   │   ├── config/              # Security, JPA Audit, OpenAPI
│   │   ├── security/            # JWT, Filters, UserDetailsService
│   │   ├── common/              # BaseEntity, ApiResponse, Constants
│   │   ├── exception/           # Global exception handling
│   │   ├── employee/            # Employee module
│   │   │   ├── entity/
│   │   │   ├── repository/
│   │   │   ├── dto/
│   │   │   ├── service/
│   │   │   └── controller/
│   │   └── auth/                # Authentication & authorization
│   │       ├── entity/
│   │       ├── repository/
│   │       ├── dto/
│   │       ├── service/
│   │       └── controller/
│   └── resources/
│       ├── application.yml
│       └── db/migration/        # Flyway SQL scripts
└── test/
    ├── java/                    # Unit & integration tests
    └── resources/
        └── application-test.yml
```

---

## Development Phases

### ✅ Phase 1: Foundation & User Management (Current)
- Employee management
- User accounts & authentication
- Role-based access control with entitlements
- JWT security
- Bootstrap admin

### 🔜 Phase 2: Customer & Product Management
- Customer records
- Brick products & quality grades
- Pricing configuration

### 🔜 Phase 3-10: (See project specification)
- Production, inventory, sales, dispatch, coal, expenses, reports, dashboard

---

## Troubleshooting

### Issue: Port 8080 already in use
```bash
# Change port in application.yml or via environment variable
export SERVER_PORT=8081
./mvnw spring-boot:run
```

### Issue: Database connection refused
- Ensure PostgreSQL is running: `systemctl status postgresql` (Linux) or check Docker
- Verify connection details in environment variables

### Issue: JWT token expired
- Default token expiration is 24 hours (86400000 ms)
- Re-login to get a new token

### Issue: 403 Forbidden on API calls
- Verify the user has the required entitlement for the endpoint
- Check the JWT token is valid and included in `Authorization: Bearer <token>` header

---

## Production Deployment

### Security Checklist
- [ ] Use strong, unique `JWT_SECRET` (minimum 256 bits)
- [ ] Change default admin password immediately
- [ ] Use environment variables for all secrets (never commit to Git)
- [ ] Enable HTTPS/TLS
- [ ] Configure database connection pooling
- [ ] Set up proper logging and monitoring
- [ ] Review and lock down firewall rules
- [ ] Enable CORS only for trusted origins
- [ ] Use prepared PostgreSQL instance with backups

### Environment Variables for Production
```bash
DB_URL=jdbc:postgresql://prod-db-host:5432/brick_kiln_db
DB_USERNAME=brick_kiln_user
DB_PASSWORD=<strong-database-password>
JWT_SECRET=<minimum-256-bit-secure-random-key>
JWT_EXPIRATION=3600000
SPRING_PROFILES_ACTIVE=prod
```

---

## Support & Contribution

For issues, feature requests, or questions, please contact the development team.

**Version**: 1.0.0-SNAPSHOT (Phase 1)

---

## License

Proprietary - All Rights Reserved
#   b a c k e n d  
 