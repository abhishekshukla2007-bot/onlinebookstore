# Online Bookstore

A RESTful backend application for an online bookstore, developed as part of the Distributed Developer KATA.

The application supports book browsing, user registration, authentication, shopping cart management and transactional order processing. The implementation emphasizes clean architecture, maintainability, security, automated testing and correctness under concurrent requests.

## 1. Features

- User registration and JWT-based authentication.
- Paginated and sortable book catalogue.
- Shopping cart management with quantity updates and item removal.
- Inventory availability validation.
- Transactional checkout and order creation.
- Idempotent checkout to prevent duplicate order processing.
- Database-level concurrency protection to prevent overselling.
- User-specific order history and order details.
- Centralized exception handling and request validation.
- Environment-specific configuration and externalized secrets.
- OpenAPI documentation.
- Automated unit, integration, concurrency and rollback tests.

## 2. Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Programming language |
| Spring Boot 4.0.10 | Application framework |
| Spring MVC | REST API implementation |
| Spring Data JPA / Hibernate | Persistence |
| Spring Security | Authentication and authorization |
| JWT (HS256) | Stateless authentication |
| BCrypt | Password hashing |
| H2 | Local development and testing |
| MySQL | Configured alternative database |
| Flyway | Database schema migrations |
| Gradle | Build and dependency management |
| JUnit 5 | Automated testing |
| Mockito | Unit testing |
| MockMvc | REST API integration testing |
| JaCoCo | Code coverage and quality enforcement |
| Springdoc OpenAPI | API documentation |
| Spring Boot Actuator | Application health monitoring |

## 3. Getting Started

### Prerequisites

- JDK 21
- Git
- Internet connectivity for initial dependency resolution
- OpenSSL or another secure random secret generator

The Gradle Wrapper is included in the repository. A separate Gradle installation is not required.

### Clone the repository

```bash
git clone <repository-url>
cd onlinebookstore/backend
```

### Build and test

Linux, macOS or Git Bash:

```bash
./gradlew clean build
```

Windows PowerShell:

```powershell
.\gradlew.bat clean build
```

The build executes automated tests and enforces a minimum line coverage of 90%.

### Run locally

The local profile uses an in-memory H2 database and initializes sample books through Flyway migrations. No external database installation is required.

Linux, macOS or Git Bash:

```bash
export JWT_SECRET="$(openssl rand -hex 32)"
export SPRING_PROFILES_ACTIVE=local

./gradlew bootRun
```

Windows PowerShell:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()

$env:SPRING_PROFILES_ACTIVE = "local"

.\gradlew.bat bootRun
```

The application starts on port 8080.

Health check:

```text
http://localhost:8080/actuator/health
```

Book catalogue:

```text
http://localhost:8080/api/v1/books
```

The JWT secret must contain at least 32 UTF-8 bytes. The application intentionally fails to start if a valid secret is not supplied.

### Running through IntelliJ IDEA

Create a Gradle Run Configuration with the following settings:

| Setting | Value |
|---|---|
| Name | OnlineBookstore - Local |
| Gradle project | backend |
| Run | bootRun |
| Environment variable | SPRING_PROFILES_ACTIVE=local |
| Environment variable | JWT_SECRET=generated-secret |

Keep the run configuration containing the secret private.

## 4. Application Architecture

The application follows a modular monolith architecture, organized around business capabilities rather than a single global layered package structure.

```mermaid
flowchart TD
    Client["REST Client / Swagger UI"]
    Security["Spring Security Filter Chain"]
    Auth["Identity Module"]
    Catalogue["Catalogue Module"]
    Cart["Shopping Cart Module"]
    Order["Order Management Module"]
    Persistence["Spring Data JPA / Hibernate"]
    DB[("H2 / MySQL")]
    Flyway["Flyway Migrations"]

    Client --> Security
    Security --> Auth
    Security --> Catalogue
    Security --> Cart
    Security --> Order

    Cart --> Catalogue
    Cart --> Auth
    Order --> Cart
    Order --> Catalogue
    Order --> Auth

    Auth --> Persistence
    Catalogue --> Persistence
    Cart --> Persistence
    Order --> Persistence

    Persistence --> DB
    Flyway --> DB
```

### Business Modules

| Module | Responsibility |
|---|---|
| Identity | User registration, credential validation and authentication |
| Catalogue | Book retrieval and inventory management |
| Cart | User-specific shopping cart operations |
| Order | Transactional checkout, idempotency and order history |
| Security | JWT configuration, authentication and CORS |
| Common | Shared exceptions, response models and reusable utilities |

### Layer Responsibilities

| Layer | Responsibility |
|---|---|
| Controller | HTTP contracts, request validation and response status codes |
| Service | Business orchestration and transaction boundaries |
| Repository | Persistence operations and database locking |
| Entity | Domain state and business invariants |
| DTO | API request and response contracts |
| Mapper | Conversion between domain objects and API responses |

JPA entities are not directly exposed through REST APIs.

## 5. Database Design

The database schema is managed through version-controlled Flyway migrations. Hibernate validates the schema instead of modifying it automatically.

```mermaid
erDiagram
    USERS ||--o| CARTS : owns
    USERS ||--o{ ORDERS : places
    CARTS ||--o{ CART_ITEMS : contains
    BOOKS ||--o{ CART_ITEMS : references
    ORDERS ||--|{ ORDER_ITEMS : contains

    USERS {
        bigint id PK
        string name
        string email UK
        string password_hash
        timestamp created_at
    }

    BOOKS {
        bigint id PK
        string isbn UK
        string title
        string author
        decimal price
        int available_stock
        timestamp created_at
        timestamp updated_at
    }

    CARTS {
        bigint id PK
        bigint user_id FK
        timestamp created_at
    }

    CART_ITEMS {
        bigint id PK
        bigint cart_id FK
        bigint book_id FK
        int quantity
    }

    ORDERS {
        bigint id PK
        bigint user_id FK
        string status
        decimal total_amount
        string idempotency_key
        timestamp created_at
    }

    ORDER_ITEMS {
        bigint id PK
        bigint order_id FK
        string book_title
        decimal unit_price
        int quantity
    }
```

The diagram represents the principal domain relationships and selected attributes.

### Database Integrity

- Unique email addresses and ISBNs.
- Maximum one shopping cart per user.
- Unique book entries within each shopping cart.
- Positive cart item quantities.
- Non-negative inventory.
- User-scoped uniqueness of checkout idempotency keys.
- Order item snapshots preserve purchase-time information independently of subsequent catalogue changes.

Monetary calculations use BigDecimal rather than floating-point arithmetic.

## 6. REST API Reference

All business endpoints are versioned under `/api/v1`.

### Authentication

| Method | Endpoint | Description | Authentication |
|---|---|---|---|
| POST | /api/v1/auth/register | Register user | No |
| POST | /api/v1/auth/login | Authenticate user | No |

### Book Catalogue

| Method | Endpoint | Description | Authentication |
|---|---|---|---|
| GET | /api/v1/books | Paginated book catalogue | No |
| GET | /api/v1/books/{id} | Retrieve book details | No |

### Shopping Cart

| Method | Endpoint | Description | Authentication |
|---|---|---|---|
| GET | /api/v1/cart | Retrieve current cart | JWT |
| POST | /api/v1/cart/items | Add book to cart | JWT |
| PUT | /api/v1/cart/items/{bookId} | Update quantity | JWT |
| DELETE | /api/v1/cart/items/{bookId} | Remove book | JWT |

### Order Management

| Method | Endpoint | Description | Authentication |
|---|---|---|---|
| POST | /api/v1/orders/checkout | Checkout shopping cart | JWT |
| GET | /api/v1/orders | Paginated order history | JWT |
| GET | /api/v1/orders/{id} | Retrieve order details | JWT |

## 7. Example API Workflow

The following examples can be executed using Git Bash, curl or an equivalent REST client.

### Register a user

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Demo User",
    "email": "demo@example.com",
    "password": "DemoPassword123"
  }'
```

Expected status: `201 Created`

### Login

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "demo@example.com",
    "password": "DemoPassword123"
  }'
```

Expected status: `200 OK`

Copy the accessToken from the response.

```bash
export TOKEN="<access-token>"
```

### Browse books

```bash
curl "http://localhost:8080/api/v1/books?page=0&size=10&sort=price,asc"
```

Expected status: `200 OK`

### Add a book to the cart

Use an existing book ID returned by the catalogue API.

```bash
curl -X POST http://localhost:8080/api/v1/cart/items \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "bookId": 1,
    "quantity": 2
  }'
```

Expected status: `200 OK`

### Retrieve the cart

```bash
curl http://localhost:8080/api/v1/cart \
  -H "Authorization: Bearer $TOKEN"
```

### Update quantity

```bash
curl -X PUT http://localhost:8080/api/v1/cart/items/1 \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"quantity":3}'
```

### Checkout

```bash
curl -X POST http://localhost:8080/api/v1/orders/checkout \
  -H "Authorization: Bearer $TOKEN" \
  -H "Idempotency-Key: demo-checkout-001"
```

Expected status: `201 Created`

Repeating the checkout request with the same idempotency key returns the previously created order without deducting inventory again.

Use a new idempotency key for a new purchase.

### Retrieve order history

```bash
curl http://localhost:8080/api/v1/orders \
  -H "Authorization: Bearer $TOKEN"
```

### Retrieve order details

```bash
curl http://localhost:8080/api/v1/orders/1 \
  -H "Authorization: Bearer $TOKEN"
```

Replace the order ID with the value returned by checkout.

## 8. Transaction Management and Concurrency

Checkout is implemented as a single database transaction.

```mermaid
sequenceDiagram
    actor Client
    participant API as OrderController
    participant Service as OrderService
    participant DB as Database

    Client->>API: Checkout with JWT and Idempotency-Key
    API->>Service: Checkout authenticated user
    Service->>DB: Acquire user-level write lock
    Service->>DB: Find existing order by user and key

    alt Order already exists
        DB-->>Service: Existing order
        Service-->>API: Existing order response
    else New checkout
        Service->>DB: Retrieve shopping cart
        Service->>DB: Lock books in ascending ID order
        Service->>Service: Validate cart and available stock
        Service->>DB: Deduct inventory
        Service->>DB: Persist order and order items
        Service->>DB: Clear shopping cart
        Note over Service,DB: Commit transaction on success
        Service-->>API: Created order response
    end

    API-->>Client: Order response
```

### Concurrency Protection

The implementation uses pessimistic database locking rather than JVM-level synchronization.

| Risk | Mitigation |
|---|---|
| Concurrent cart modifications | User-level database write lock |
| Duplicate checkout requests | User lock and idempotency key |
| Concurrent purchases of the same book | Book-level pessimistic write lock |
| Inventory overselling | Stock revalidation during checkout |
| Deadlock risk | Consistent ascending book ID lock ordering |
| Partial checkout failure | Transaction rollback |
| Duplicate order persistence | Database uniqueness constraint |

Database-level locking avoids relying on a single application instance for concurrency protection.

Adding an item to a cart does not reserve inventory. Availability is checked again during checkout.

### Idempotency

The checkout endpoint requires an Idempotency-Key header.

The key is scoped to the authenticated user. A successfully processed key identifies the original order, allowing a client to safely retry after a network interruption or an uncertain response.

The idempotency lookup occurs before cart validation because a successful previous checkout would already have cleared the cart.

### Transaction Rollback

Inventory deduction, order persistence and cart clearing belong to the same transaction.

If checkout fails with a rollback-triggering exception, the transaction is rolled back to avoid partial updates.

## 9. Security

The application uses stateless JWT authentication.

- Passwords are hashed using BCrypt.
- JWT signatures are verified using HS256.
- JWT issuer and token validity timestamps are validated.
- Secrets are supplied externally through environment variables.
- Protected APIs derive user identity from the authenticated JWT.
- Users can access only their own cart and orders.
- Authentication is not required for registration, login and catalogue browsing.
- Unspecified endpoints are denied by default.
- CORS origins are externally configurable.
- Sensitive internal exception details are not intentionally exposed through API responses.

CSRF protection is disabled because authentication uses bearer tokens supplied through the Authorization header rather than session cookies.

HTTPS termination and infrastructure-level security are deployment responsibilities.

## 10. Error Handling

The application uses centralized exception handling and appropriate HTTP status codes.

| Status | Meaning |
|---|---|
| 200 OK | Successful retrieval or update |
| 201 Created | User registration or checkout |
| 204 No Content | Successful item removal |
| 400 Bad Request | Invalid request or missing required parameter |
| 401 Unauthorized | Missing or invalid authentication |
| 403 Forbidden | Access denied |
| 404 Not Found | Requested resource unavailable |
| 409 Conflict | Duplicate email, insufficient stock or empty cart |

Business and validation errors use structured ProblemDetail responses where applicable. Authentication failures may be returned directly by Spring Security.

## 11. Testing Strategy

The project includes automated tests across multiple application layers.

| Test Category | Coverage |
|---|---|
| Domain unit tests | Cart operations, inventory and business invariants |
| Service unit tests | Business orchestration and failure scenarios |
| Repository tests | Persistence and database constraints |
| Controller tests | Request validation and HTTP contracts |
| Integration tests | End-to-end API behaviour |
| Security tests | JWT validation, authorization and CORS |
| Concurrency tests | Concurrent cart operations and checkout |
| Rollback tests | Transactional failure recovery |
| OpenAPI tests | API documentation and security configuration |

The development approach includes incremental implementation, automated regression testing and test-driven practices for selected features and failure scenarios.

### Run all tests

```bash
./gradlew test
```

### Run a specific test class

```bash
./gradlew test --tests "*OrderConcurrencyTest"
```

### Generate coverage report

```bash
./gradlew clean build jacocoTestReport
```

Coverage report:

```text
backend/build/reports/jacoco/test/html/index.html
```

Test execution report:

```text
backend/build/reports/tests/test/index.html
```

### Coverage Quality Gate

The Gradle build enforces a minimum JaCoCo line coverage of 90%.

The generated JaCoCo report provides the actual coverage achieved by the current revision.

## 12. Environment Configuration

| Profile | Database | Purpose |
|---|---|---|
| local | H2 in-memory | Development and demonstration |
| test | H2 in-memory | Automated testing |
| prod | MySQL | Production-oriented configuration |

### Environment Variables

| Variable | Description |
|---|---|
| SPRING_PROFILES_ACTIVE | Active application profile |
| JWT_SECRET | Mandatory JWT signing secret |
| DB_URL | MySQL JDBC connection URL |
| DB_USERNAME | MySQL username |
| DB_PASSWORD | MySQL password |
| CORS_ALLOWED_ORIGINS | Optional approved browser origins |
| API_DOCS_ENABLED | Optional production API documentation flag |

Database credentials are required when using the production profile.

An `.env.example` file documents the expected variables. Spring Boot does not automatically load this file; variables must be supplied through the execution environment.

## 13. OpenAPI Documentation

OpenAPI documentation is configured using Springdoc.

When enabled, the intended endpoints are:

```text
http://localhost:8080/v3/api-docs
http://localhost:8080/swagger-ui/index.html
```

Documentation access is disabled by default and can be enabled through environment-specific configuration.

OpenAPI integration tests are included. Manual Swagger UI verification remains outstanding; the REST APIs can also be exercised directly using curl or Postman.

## 14. Design Decisions

| Decision | Rationale |
|---|---|
| Modular monolith | Avoid unnecessary distributed-system complexity |
| REST API versioning | Provide an explicit and evolvable API contract |
| DTOs and mappers | Separate persistence models from external contracts |
| Domain methods | Encapsulate business invariants |
| Order factory method | Centralize order construction |
| Pessimistic locking | Protect inventory and concurrent checkout |
| JWT authentication | Support stateless REST API authentication |
| Flyway migrations | Ensure reproducible database schema management |
| H2 for local execution | Simplify application setup and evaluation |
| JaCoCo quality gate | Enforce measurable automated test coverage |

Design patterns are applied where they solve concrete problems rather than introducing unnecessary abstractions.

## 15. Assumptions and Known Limitations

- This submission focuses on backend implementation, as agreed for the delivery scope.
- Java 21 was selected instead of the Java 8/17 versions mentioned in the original assignment.
- JWT-based authentication is used for the registration and login workflow.
- Checkout represents simulated order confirmation. External payment processing is outside the scope.
- Inventory is deducted during checkout rather than reserved when books are added to a cart.
- The application uses a single currency.
- Local H2 data is not retained across application restarts.
- MySQL configuration is provided, but MySQL-specific integration and concurrency verification have not been completed.
- Docker-based deployment is deferred.
- Manual Swagger UI verification remains outstanding.
- Production concerns such as rate limiting, distributed monitoring, secret rotation and deployment infrastructure are outside the current implementation scope.

## 16. Development Workflow

Development is organized through feature branches, incremental commits and pull requests.

The implementation uses conventional commit-style messages to distinguish features, tests, refactoring, build configuration and documentation changes.

Automated regression testing and coverage verification are performed as part of the Gradle build.

---

Developed as part of the Distributed Developer Online Bookstore KATA.