# 🏦 MiniBank — Full-Stack Banking Application

A full-stack internet banking application built with **Java 21**, **Spring Boot 4.1.1**, **PostgreSQL**, and **Gradle 9.6.0 multi-module** architecture (backend), paired with a lightweight **Bootstrap 5.3 + Vanilla JavaScript** client (`MiniBankClient`).

Designed with production-oriented banking practices: **Stateless JWT + Hybrid Google OAuth2**, **Idempotency-Key** protection against duplicate transfers, **Optimistic Locking (`@Version`)**, polymorphic **Checking vs. Savings** account policies, **OpenPDF** bank statement generation, centralized exception handling, and **107 JUnit 5 + Mockito unit tests**.

---

## 📌 Project Overview

MiniBank simulates an internet banking system where customers can register or sign in with Google, manage Checking and Savings accounts, execute idempotent internal/external transfers, filter transaction history, and export PDF account statements. The project evolved iteratively from a Java SE console app to a multi-module Spring Boot REST API with a decoupled web client.

### Evolution of the Project

| Version | Repository | Technologies |
|---|---|---|
| v1 — Console App | `MiniBank` | Java SE, OOP |
| v2 — Web App (JDBC) | `MiniBankWebApp` | JDBC, Servlet/JSP |
| v3 — Spring MVC | `MiniBankWebAppByUsingSpringMVC` | Spring MVC, Thymeleaf |
| v4 — REST API | `MiniBankRestApi` | Java 21, Spring Boot 4.1.1, Spring Security, JWT, OAuth2, PostgreSQL, Gradle |
| v5 — REST Client | `MiniBankClient` | HTML5, CSS3, Bootstrap 5.3, Vanilla JS (`fetch`) |

---

## ✨ Key Features

- **Stateless JWT & Hybrid Google OAuth2 Authentication**
  - Local registration/login with **BCrypt** password hashing and **JWT Bearer tokens** (`jjwt 0.12.6`).
  - Google OAuth2 (OIDC) sign-in with automatic customer provisioning and a `hasLocalPassword` flag so OAuth2 users can set an initial local password without needing a current password.
- **Polymorphic Account Policies (`CheckingAccount` vs. `SavingsAccount`)**
  - JPA `SINGLE_TABLE` inheritance with rich domain behavior (no `instanceof` branching in services):
  - **Checking Account:** 24/7 unrestricted transfers, `0%` fee, no daily withdrawal cap.
  - **Savings Account:**
    - Night-time anti-fraud restriction (`00:00 – 06:00`) powered by injectable `java.time.Clock`.
    - Tiered `2%` fee (`RoundingMode.HALF_EVEN`) on the portion of a withdrawal exceeding `500.00 AZN`.
    - Daily withdrawal limit of `20%` of the day's opening balance, with a full-withdrawal exemption when balance is below `50.00 AZN`.
- **Safe Atomic Account Opening & Audit Protection**
  - New accounts open with `0.00 AZN` by default or can be funded atomically (`@Transactional`) via transfer from an existing owned account (`sourceAccountId`).
  - No `CascadeType.REMOVE` on account transactions; deleting accounts with remaining balance or transaction history is blocked (`409 Conflict`).
- **Idempotent Money Transfers & Concurrency Safety**
  - `Idempotency-Key` header support (`REQUIRES_NEW` lock acquisition, SHA-256 request payload hashing, `Idempotency-Replayed` response header, `409 Conflict` on payload mismatch or concurrent race).
  - `@Version` Optimistic Locking on `Accounts` to prevent lost updates during concurrent transfers.
  - Smart Quick Transfer routing (prefers fee-free Checking accounts over Savings accounts).
  - Batch `JOIN FETCH` recipient loading to eliminate N+1 queries.
- **Transaction History & OpenPDF Statement Export**
  - Filter transactions by `keyword`, `type` (`INCOMING` / `OUTGOING` / `INTERNAL` / `ALL`), and `date` (`yyyy-MM-dd`).
  - Download formatted PDF bank statements (`GET /transaction-history/export/pdf`) generated with **OpenPDF 2.0.3**.
- **Consistent API Contract & Error Handling**
  - Unified generic `ApiResponse<T>` envelope across all REST controllers.
  - Centralized `@RestControllerAdvice` (`GlobalExceptionHandler`) returning structured `ErrorResponseDTO` responses with proper HTTP status codes (`400`, `401`, `403`, `404`, `409`, `500`) and Jakarta Bean Validation (`@Valid`) field errors.

---

## 🛠️ Tech Stack

### Backend (`MiniBankRestApi`)
| Technology | Usage |
|---|---|
| Java 21 | Core language |
| Spring Boot 4.1.1 | Application framework |
| Spring Web MVC | REST controllers |
| Spring Security & OAuth2 Client | Stateless JWT filter chain, BCrypt, Google OAuth2 |
| Spring Data JPA / Hibernate | ORM, JPQL, `SINGLE_TABLE` inheritance, `@Version` locking |
| PostgreSQL | Relational database |
| MapStruct | Compile-time Entity ↔ DTO mapping |
| Jakarta Bean Validation | DTO request validation (`@Valid`) |
| JJWT (`0.12.6`) | JWT generation & verification |
| OpenPDF (`2.0.3`) | PDF transaction statement export |
| Gradle 9.6.0 | Multi-module build tool (with JaCoCo coverage) |
| JUnit 5 + Mockito | Unit testing (**107 tests**) |

### Frontend (`MiniBankClient`)
| Technology | Usage |
|---|---|
| HTML5 / CSS3 | Page structure and styling |
| Vanilla JavaScript (ES6+) | `fetch` API calls, safe DOM rendering (`textContent`) |
| Bootstrap 5.3 + Bootstrap Icons | Responsive UI components |

---

## 🏗️ Architecture

```text
MiniBankRestApi/
├── settings.gradle
├── gradlew / gradlew.bat
├── MiniBankByUsingSpring/                   ← Core domain module
│   └── src/main/java/com/company/MiniBankByUsingSpring/
│       ├── accounts/                        ← Accounts (SINGLE_TABLE), Checking/Savings, AccountService
│       ├── config/                          ← TimeConfig (injectable Clock bean)
│       ├── customers/                       ← Customers, Person (@MappedSuperclass), CustomerService
│       ├── transaction/                     ← Transaction, IdempotencyRecord, IdempotencyService
│       ├── exception/                       ← Custom domain exceptions
│       └── util/                            ← IdentifierUtil (IBAN & customer ID generation)
│
└── MiniBankWebAppByUsingRest/               ← REST API & Security module
    └── src/main/java/com/company/MiniBankWebAppByUsingRest/
        ├── account/                         ← AccountsRestController, DTOs, AccountsMapper
        ├── auth/                            ← LoginRestController, RegisterRestController, RegisterDTO
        ├── common/dto/                      ← Generic ApiResponse<T>
        ├── customer/                        ← CustomersRestController, ChangePasswordDTO, CustomersMapper
        ├── exception/                       ← GlobalExceptionHandler (@RestControllerAdvice), ErrorResponseDTO
        ├── security/                        ← SecurityConfig, JwtRequestFilter, JwtUtil, OAuth2 handlers
        └── transaction/                     ← MoneyTransferRestController, TransactionHistoryRestController,
                                               TransactionHistoryQueryService, TransactionPdfExportService
```

---

## 🚀 Getting Started

### Prerequisites

- **Java 21+**
- **PostgreSQL 15+**
- **Gradle Wrapper** (included in the repository — no separate Gradle install required)

### 1. Clone the repositories

```bash
git clone https://github.com/alimamedzada/MiniBankRestApi.git
git clone https://github.com/alimamedzada/MiniBankClient.git
```

### 2. Configure PostgreSQL

Create the database in PostgreSQL:

```sql
CREATE DATABASE minibank;
```

Create or update `MiniBankWebAppByUsingRest/src/main/resources/application.properties`:

```properties
server.port=8080
server.servlet.context-path=/minibankrest

spring.datasource.url=jdbc:postgresql://localhost:5432/minibank
spring.datasource.username=postgres
spring.datasource.password=YOUR_DB_PASSWORD
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update

jwt.secret=YOUR_BASE64_OR_32_PLUS_CHAR_JWT_SECRET
jwt.expiration-ms=1200000

app.frontend.url=http://localhost:8081

spring.security.oauth2.client.registration.google.client-id=YOUR_GOOGLE_CLIENT_ID
spring.security.oauth2.client.registration.google.client-secret=YOUR_GOOGLE_CLIENT_SECRET
spring.security.oauth2.client.registration.google.scope=profile,email
```

### 3. Run the backend

```bash
cd MiniBankRestApi
./gradlew :MiniBankWebAppByUsingRest:bootRun
```

*(On Windows PowerShell/CMD, use `.\gradlew.bat :MiniBankWebAppByUsingRest:bootRun`.)*

The REST API will be available at: `http://localhost:8080/minibankrest`

### 4. Run the frontend client

```bash
cd MiniBankClient/MiniBankWebAppByUsingRestClient
./gradlew bootRun
```

*(On Windows PowerShell/CMD, use `.\gradlew.bat bootRun`.)*

The web client will be available at: `http://localhost:8081/minibankrestclient`

---

## 📡 API Endpoints

### Authentication
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/authenticate` | Public | Authenticate with username/password and receive a JWT |
| `POST` | `/register` | Public | Register a new customer (`201 Created`, 8+ char password) |
| `GET` | `/oauth2/authorization/google` | Public | Sign in via Google OAuth2 |

### Customer & Profile
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `GET` | `/customer` | Bearer JWT | Get customer profile, `hasLocalPassword`, total balance, and recent transactions |
| `POST` | `/change-password` | Bearer JWT | Change local password (or set initial local password for Google OAuth2 users) |

### Accounts
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `GET` | `/accounts` | Bearer JWT | List all owned accounts and total balance |
| `GET` | `/accounts/{id}` | Bearer JWT | Get account details (owner-only; returns `403` on unauthorized access) |
| `POST` | `/create-new-account` | Bearer JWT | Open a new Checking or Savings account (`0.00` or funded via `sourceAccountId`) |

### Transfers
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `GET` | `/money-transfer` | Bearer JWT | Get transfer page data (owned accounts + recent recipients) |
| `POST` | `/transfer-process` | Bearer JWT | Execute an internal/external transfer (supports `Idempotency-Key` header) |
| `POST` | `/quick-transfer-process` | Bearer JWT | Execute a quick transfer preferring Checking accounts (supports `Idempotency-Key`) |

### Transaction History & Export
| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `GET` | `/transaction-history` | Bearer JWT | Get filtered transaction history (`keyword`, `type`, `date`) |
| `GET` | `/transaction-history/export/pdf` | Bearer JWT | Export filtered transaction history as a downloadable PDF statement |

**Query parameters for `/transaction-history` & `/transaction-history/export/pdf`:**
- `keyword` — search by recipient IBAN or description
- `type` — `INCOMING`, `OUTGOING`, `INTERNAL`, or `ALL`
- `date` — filter by date (`yyyy-MM-dd`)

---

## 🧪 Tests

The project includes **107 unit tests** written with **JUnit 5** and **Mockito** across both modules:

```bash
./gradlew test
```

*(On Windows: `.\gradlew.bat test`)*

### Test Suites
- **Core Module (`MiniBankByUsingSpring`):** `AccountServiceTest`, `CustomerServiceTest`, `TransactionServiceTest`, `IdempotencyServiceTest`
- **REST & Security Module (`MiniBankWebAppByUsingRest`):** `AccountsRestControllerTest`, `LoginRestControllerTest`, `RegisterRestControllerTest`, `CustomersRestControllerTest`, `MoneyTransferRestControllerTest`, `TransactionHistoryRestControllerTest`, `TransactionHistoryQueryServiceTest`, `TransactionPdfExportServiceTest`, `TransactionDTOTest`, `ApiResponseTest`, `GlobalExceptionHandlerTest`, `JwtRequestFilterTest`, `JwtUtilTest`, `MyUserDetailsServiceTest`, `OAuth2LoginSuccessHandlerTest`

---

## 🔐 Security Highlights

- **BCrypt** password hashing with random BCrypt passwords for OAuth2-only accounts
- **Stateless JWT** authentication enforced on all endpoints except `/api/authenticate`, `/register`, `/login/**`, and `/oauth2/**`
- **IDOR Prevention:** Account details, transfers, and funded account creation verify resource ownership against `Principal`
- **Strict CORS** restricted to the configured client origin with explicit `Idempotency-Key`, `Idempotency-Replayed`, and `Content-Disposition` headers
- **XSS Prevention** on the client via `textContent` / DOM APIs instead of unsafe `innerHTML`

---

## 📁 Related Repositories

| Repository | Description |
|---|---|
| [MiniBank](https://github.com/alimamedzada/MiniBank) | v1 — Console application |
| [MiniBankWebApp](https://github.com/alimamedzada/MiniBankWebApp) | v2 — JDBC + Servlet/JSP |
| [MiniBankWebAppByUsingSpringMVC](https://github.com/alimamedzada/MiniBankWebAppByUsingSpringMVC) | v3 — Spring MVC |
| [MiniBankRestApi](https://github.com/alimamedzada/MiniBankRestApi) | v4 — Spring Boot REST API ✅ |
| [MiniBankClient](https://github.com/alimamedzada/MiniBankClient) | v5 — JavaScript frontend client ✅ |

---

## 👤 Author

**Ali Mamedzada**
- GitHub: [@alimamedzada](https://github.com/alimamedzada)
- Email: alimamedzada@gmail.com

---

## 📄 License

This project is open source and available for educational purposes.
