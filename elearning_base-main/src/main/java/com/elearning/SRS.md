# Software Requirements Specification (SRS)
## E-Learning Platform — Certificate Feature
**Version:** 1.0  
**Date:** 2026-07-08  
**Project:** `elearning-base`  
**Base Package:** `com.elearning`

---

## Table of Contents

1. [Project Overview](#1-project-overview)
2. [Existing System](#2-existing-system)
3. [Functional Requirements](#3-functional-requirements)
4. [Data Design](#4-data-design)
5. [Entity Relationship](#5-entity-relationship)
6. [REST API Design](#6-rest-api-design)
7. [Lookup Algorithm](#7-lookup-algorithm)
8. [Authorization](#8-authorization)
9. [Business Rules](#9-business-rules)
10. [Error Cases](#10-error-cases)
11. [Assumptions](#11-assumptions)

---

## 1. Project Overview

The **E-Learning Platform** is a Spring Boot REST API that enables users to register, log in, and interact with online courses. The platform currently supports two roles — **STUDENT** and **INSTRUCTOR** — and uses stateless JWT-based authentication.

This document specifies the requirements for adding a **Certificate** feature to the existing system. A certificate is a verifiable credential issued to a student upon completing a course. Certificates have a defined validity period of one year, can be revoked by authorized parties, and are publicly verifiable by a unique code.

### Goals

- Provide students with a formal, time-bound record of course completion.
- Allow instructors to issue and revoke certificates for their own courses.
- Enable public certificate lookup by `certificateCode` without authentication.
- Maintain a complete audit trail of issuance and revocation.

---

## 2. Existing System

### 2.1 Technology Stack

| Component | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.2.4 |
| Build Tool | Gradle |
| Security | Spring Security + JWT (jjwt 0.11.5) |
| Persistence | Spring Data JPA + Hibernate |
| Database | MySQL |
| Utilities | Lombok |

### 2.2 Package Structure

```
com.elearning
├── advice/              ApiResponse<T> wrapper, GlobalExceptionHandler
├── controllers/         AuthController, CourseController
├── exceptions/          BusinessException
├── models/
│   ├── dto/             AuthRequest, RegisterRequest
│   ├── entities/        User, Course
│   ├── repositories/    UserRepository, CourseRepository
│   └── services/        AuthService
└── security/
    ├── jwt/             JwtUtil, JwtAuthenticationFilter
    ├── principal/       CustomUserDetailsService
    └── exceptions/      CustomAuthenticationEntryPoint, CustomAccessDeniedHandler
```

### 2.3 Existing Entities

**User** — represents a platform member.

| Field | Type | Notes |
|---|---|---|
| `id` | `Long` | Primary key |
| `fullName` | `String` | Display name |
| `email` | `String` | Login identifier (unique) |
| `password` | `String` | BCrypt-encoded |
| `role` | `String` | `"STUDENT"` or `"INSTRUCTOR"` |

**Course** — represents a learning course.

| Field | Type | Notes |
|---|---|---|
| `id` | `Long` | Primary key |
| `title` | `String` | Course name |
| `description` | `String` | Course summary |
| `instructor` | `User` | `@ManyToOne` FK to `users.id` |

### 2.4 Existing API Endpoints

| Method | Path | Access | Description |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | Public | Register a new user as STUDENT |
| `POST` | `/api/v1/auth/login` | Public | Login; returns JWT |
| `GET` | `/api/v1/courses` | Authenticated | List all courses |

### 2.5 Response Envelope

All API responses use the `ApiResponse<T>` generic wrapper:

```json
{
  "data": <T or null>,
  "message": "...",
  "code": <HTTP status code>
}
```

### 2.6 Known Gaps Relevant to This Feature

- No role-based access control (`@PreAuthorize`) is enforced yet — this feature introduces it.
- `CourseController` currently bypasses the service layer — the new `CertificateController` must follow the correct layered pattern.
- Security error responses (401/403) use a different shape than `ApiResponse` — this inconsistency is acknowledged but out of scope for this feature.

---

## 3. Functional Requirements

### 3.1 Certificate Issuance

| ID | Requirement |
|---|---|
| FR-01 | An INSTRUCTOR can issue a certificate to a STUDENT for a specific course. |
| FR-02 | The INSTRUCTOR must own the course (i.e., be its `instructor`) to issue a certificate for it. |
| FR-03 | A `certificateCode` must be generated automatically and must be globally unique. |
| FR-04 | `issueDate` is set to the current date and time at the moment of issuance. |
| FR-05 | `expiryDate` is automatically set to exactly one year after `issueDate`. |
| FR-06 | The initial `status` of every newly issued certificate is `ACTIVE`. |
| FR-07 | A STUDENT may not hold more than one active certificate for the same course. |

### 3.2 Certificate Revocation

| ID | Requirement |
|---|---|
| FR-08 | An INSTRUCTOR can revoke any certificate issued for a course they own. |
| FR-09 | Upon revocation, `status` is set to `REVOKED` and `revokedDate` is recorded. |
| FR-10 | A certificate that is already `REVOKED` or `EXPIRED` cannot be revoked again. |

### 3.3 Certificate Lookup

| ID | Requirement |
|---|---|
| FR-11 | Any caller (authenticated or not) can look up a certificate by its `certificateCode`. |
| FR-12 | The lookup response must include the certificate's current status. |
| FR-13 | If the `certificateCode` does not exist, the system returns a 404 error. |

### 3.4 Certificate Listing

| ID | Requirement |
|---|---|
| FR-14 | A STUDENT can retrieve all their own certificates. |
| FR-15 | An INSTRUCTOR can retrieve all certificates issued for courses they own. |
| FR-16 | A STUDENT cannot retrieve another student's certificates. |

---

## 4. Data Design

### 4.1 New Entity: `Certificate`

**Table name:** `certificates`

| Field | Java Type | Column | Constraint | Description |
|---|---|---|---|---|
| `id` | `Long` | `id` | PK, AUTO_INCREMENT, NOT NULL | Surrogate primary key. Follows the `User` and `Course` pattern. |
| `certificateCode` | `String` | `certificate_code` | UNIQUE, NOT NULL | A globally unique, human-readable code. Used for public verification without exposing internal IDs. |
| `issueDate` | `LocalDateTime` | `issue_date` | NOT NULL | The exact moment of certificate issuance. Serves as the anchor for expiry calculation and audit purposes. |
| `expiryDate` | `LocalDateTime` | `expiry_date` | NOT NULL | Stored explicitly as `issueDate + 365 days`. Enables indexed queries and batch expiry jobs. Immutable after creation. |
| `status` | `String` | `status` | NOT NULL, DEFAULT `'ACTIVE'` | The lifecycle state of the certificate. One of `ACTIVE`, `EXPIRED`, or `REVOKED`. |
| `revokedDate` | `LocalDateTime` | `revoked_date` | NULLABLE | Populated only when the certificate is revoked. `NULL` indicates the certificate has never been revoked. |
| `user` | `User` | `user_id` | FK → `users.id`, NOT NULL | The student who holds this certificate. A certificate must always have an owner. |
| `course` | `Course` | `course_id` | FK → `courses.id`, NOT NULL | The course for which this certificate was issued. Provides full traceability. |

### 4.2 Status Values

| Value | Meaning | Transition |
|---|---|---|
| `ACTIVE` | Certificate is valid and within its expiry window | Initial state at issuance |
| `EXPIRED` | `expiryDate` has passed | Set by a scheduled job or derived at read time |
| `REVOKED` | Manually revoked by the course instructor | Set via the revoke endpoint |

### 4.3 `certificateCode` Format

The code should be human-readable and verifiable. Recommended format:

```
CERT-{YEAR}-{8 uppercase alphanumeric characters}
```

Example: `CERT-2026-A1B2C3D4`

The code is generated by the service layer using `UUID`-based or random string logic and must be verified for uniqueness before persisting.

---

## 5. Entity Relationship

### 5.1 Relationships

| Relationship | Type | Description |
|---|---|---|
| `Certificate` → `User` | `@ManyToOne` | Many certificates may be held by one user. FK: `user_id`. |
| `Certificate` → `Course` | `@ManyToOne` | Many certificates may be issued for one course. FK: `course_id`. |
| `Course` → `User` (existing) | `@ManyToOne` | One course has one instructor. FK: `instructor_id`. |

### 5.2 Diagram

```
┌──────────────────────┐         ┌──────────────────────────────────────┐         ┌──────────────────────────┐
│        users         │         │              certificates             │         │         courses          │
├──────────────────────┤         ├──────────────────────────────────────┤         ├──────────────────────────┤
│ id (PK)              │◄────────│ user_id (FK, NOT NULL)               │────────►│ id (PK)                  │
│ fullName             │         │ course_id (FK, NOT NULL)             │◄────────│ title                    │
│ email                │         ├──────────────────────────────────────┤         │ description              │
│ password             │         │ id (PK)                              │         │ instructor_id (FK)       │◄──┐
│ role                 │◄────────│ certificate_code (UNIQUE, NOT NULL)  │         └──────────────────────────┘   │
└──────────────────────┘         │ issue_date (NOT NULL)                │                                        │
                                 │ expiry_date (NOT NULL)               │         instructor is also a User ──────┘
                                 │ status (NOT NULL)                    │
                                 │ revoked_date (NULLABLE)              │
                                 └──────────────────────────────────────┘
```

### 5.3 Composite Uniqueness Constraint

The pair `(user_id, course_id)` must be **unique** in the `certificates` table.  
This enforces the business rule that a student may only hold one certificate per course at any given time.

---

## 6. REST API Design

All endpoints follow the existing convention: base path `/api/v1/`, JSON body, and `ApiResponse<T>` response envelope.

### 6.1 Endpoint Table

| Method | Path | Auth | Role | Description |
|---|---|---|---|---|
| `POST` | `/api/v1/certificates` | ✅ | `INSTRUCTOR` | Issue a new certificate |
| `PATCH` | `/api/v1/certificates/{id}/revoke` | ✅ | `INSTRUCTOR` | Revoke a certificate |
| `GET` | `/api/v1/certificates/verify/{certificateCode}` | ❌ | Public | Look up a certificate by code |
| `GET` | `/api/v1/certificates/my` | ✅ | `STUDENT` | Get all certificates of the logged-in student |
| `GET` | `/api/v1/certificates/course/{courseId}` | ✅ | `INSTRUCTOR` | Get all certificates for a course the instructor owns |

### 6.2 Request & Response Schemas

#### `POST /api/v1/certificates` — Issue Certificate

**Request Body:**
```json
{
  "userId": 3,
  "courseId": 7
}
```

**Success Response `200 OK`:**
```json
{
  "data": {
    "id": 1,
    "certificateCode": "CERT-2026-A1B2C3D4",
    "issueDate": "2026-07-08T12:00:00",
    "expiryDate": "2027-07-08T12:00:00",
    "status": "ACTIVE",
    "revokedDate": null,
    "userId": 3,
    "courseId": 7
  },
  "message": "Certificate issued successfully",
  "code": 200
}
```

---

#### `PATCH /api/v1/certificates/{id}/revoke` — Revoke Certificate

**No request body required.**

**Success Response `200 OK`:**
```json
{
  "data": {
    "id": 1,
    "certificateCode": "CERT-2026-A1B2C3D4",
    "status": "REVOKED",
    "revokedDate": "2026-08-01T09:30:00"
  },
  "message": "Certificate revoked successfully",
  "code": 200
}
```

---

#### `GET /api/v1/certificates/verify/{certificateCode}` — Public Lookup

**No authentication required.**

**Success Response `200 OK`:**
```json
{
  "data": {
    "certificateCode": "CERT-2026-A1B2C3D4",
    "issueDate": "2026-07-08T12:00:00",
    "expiryDate": "2027-07-08T12:00:00",
    "status": "ACTIVE",
    "courseTitle": "Introduction to Java",
    "studentName": "Nguyen Van A"
  },
  "message": "Certificate found",
  "code": 200
}
```

---

#### `GET /api/v1/certificates/my` — Student's Own Certificates

**Success Response `200 OK`:**
```json
{
  "data": [ ... list of CertificateResponse objects ... ],
  "message": "Fetched certificates successfully",
  "code": 200
}
```

---

#### `GET /api/v1/certificates/course/{courseId}` — Certificates by Course

**Success Response `200 OK`:**
```json
{
  "data": [ ... list of CertificateResponse objects ... ],
  "message": "Fetched certificates for course successfully",
  "code": 200
}
```

---

## 7. Lookup Algorithm

The public certificate verification endpoint (`GET /api/v1/certificates/verify/{certificateCode}`) uses the following algorithm:

```
FUNCTION verifyCertificate(certificateCode):

  1. Query the certificates table WHERE certificate_code = certificateCode

  2. IF no record found:
       THROW BusinessException(404, "Certificate not found")

  3. IF record found:
       a. Check whether status = 'ACTIVE' AND expiryDate < NOW()
          → IF true: update status to 'EXPIRED' (lazy expiry update)

       b. Build and return a response containing:
            - certificateCode
            - issueDate
            - expiryDate
            - status (current, post-check)
            - courseTitle (from joined Course)
            - studentName (from joined User.fullName)

  4. Return ApiResponse.success(response, "Certificate found")
```

> **Note on Expiry Strategy:** Expiry can be handled in two ways:
> - **Lazy** (above): Status is updated to `EXPIRED` the first time the record is read after its `expiryDate` passes. Simple to implement; no background job required.
> - **Eager (Scheduled Job)**: A scheduled task runs nightly and bulk-updates all certificates where `expiry_date < NOW()` and `status = 'ACTIVE'` to `EXPIRED`. More consistent for reporting. Both strategies are acceptable; this SRS recommends the lazy approach for initial implementation.

---

## 8. Authorization

### 8.1 Role-Based Access Control

This feature introduces the first use of role-based authorization in the project.

| Endpoint | Required Role | Additional Check |
|---|---|---|
| `POST /api/v1/certificates` | `INSTRUCTOR` | Must be the instructor of the specified `courseId` |
| `PATCH /api/v1/certificates/{id}/revoke` | `INSTRUCTOR` | Must be the instructor of the course this certificate belongs to |
| `GET /api/v1/certificates/verify/{code}` | None (public) | — |
| `GET /api/v1/certificates/my` | `STUDENT` | Returns only the authenticated user's own certificates |
| `GET /api/v1/certificates/course/{courseId}` | `INSTRUCTOR` | Must be the instructor of the specified `courseId` |

### 8.2 Ownership Enforcement

Role alone is not sufficient for write operations. The service layer must additionally verify **resource ownership**:

- **Issue / Revoke / List by course:** The authenticated user's `id` must match `course.instructor.id`. If not, throw `BusinessException(403, "You are not the instructor of this course")`.

### 8.3 Principal Extraction

The authenticated user's identity is read from the `SecurityContextHolder`. The email (used as `username`) is used to look up the full `User` entity to retrieve the `id` and `role`.

---

## 9. Business Rules

| ID | Rule |
|---|---|
| BR-01 | `expiryDate` is always `issueDate + 365 days`. No other duration is permitted. |
| BR-02 | A student may hold at most one certificate per course. Attempting to issue a second one raises an error. |
| BR-03 | Only an INSTRUCTOR may issue a certificate, and only for a course they own. |
| BR-04 | Only an INSTRUCTOR who owns the course may revoke a certificate issued for it. |
| BR-05 | A certificate with status `REVOKED` or `EXPIRED` cannot be revoked again. |
| BR-06 | `revokedDate` must be `NULL` for any certificate that is not in the `REVOKED` state. |
| BR-07 | `certificateCode` is system-generated, immutable after creation, and must be globally unique. |
| BR-08 | The `userId` in an issue request must correspond to a user with role `STUDENT`. |
| BR-09 | The `courseId` in an issue request must reference an existing course. |
| BR-10 | Once issued, `issueDate` and `expiryDate` are immutable — they cannot be changed. |

---

## 10. Error Cases

| Scenario | HTTP Status | Error Code | Message |
|---|---|---|---|
| Course not found during issuance | `404` | 404 | `"Course not found"` |
| User (student) not found during issuance | `404` | 404 | `"User not found"` |
| Issuing instructor does not own the course | `403` | 403 | `"You are not the instructor of this course"` |
| Student already has a certificate for this course | `400` | 400 | `"Certificate already issued for this student and course"` |
| Target user is not a STUDENT | `400` | 400 | `"Certificate can only be issued to a student"` |
| Certificate not found by ID (revoke) | `404` | 404 | `"Certificate not found"` |
| Revoking instructor does not own the course | `403` | 403 | `"You are not the instructor of this course"` |
| Certificate is already revoked | `400` | 400 | `"Certificate is already revoked"` |
| Certificate is already expired | `400` | 400 | `"Certificate is already expired"` |
| Certificate not found by `certificateCode` (verify) | `404` | 404 | `"Certificate not found"` |
| Unauthenticated request to protected endpoint | `401` | 401 | `"Full authentication is required to access this resource"` |
| Authenticated but insufficient role | `403` | 403 | `"You don't have permission to access this resource"` |

All errors are returned using the existing `ApiResponse.error(code, message)` convention via `GlobalExceptionHandler` and `BusinessException`.

---

## 11. Assumptions

| ID | Assumption |
|---|---|
| A-01 | Course completion tracking is out of scope. The instructor manually triggers certificate issuance — there is no automated completion detection. |
| A-02 | The `certificateCode` generation strategy (UUID-based or random alphanumeric) is an implementation detail left to the developer, as long as uniqueness is guaranteed before insertion. |
| A-03 | Expiry enforcement uses the **lazy strategy**: status is updated to `EXPIRED` when the certificate is first read after its `expiryDate` passes. A scheduled batch job may be added later. |
| A-04 | A revoked certificate cannot be reinstated. Re-issuance would require creating a new certificate record. |
| A-05 | The `(user_id, course_id)` unique constraint applies globally — including across `REVOKED` certificates. A student cannot receive a new certificate for a course for which a prior (even revoked) certificate exists, unless that old record is deleted. |
| A-06 | The public `/verify/{certificateCode}` endpoint intentionally exposes the student's name and course title. This is acceptable as certificates are intended to be shareable credentials. |
| A-07 | JWT token validity (10 hours) remains unchanged. Certificate operations do not affect token lifetime. |
| A-08 | Role-based access is enforced at the service layer using `SecurityContextHolder`, not via `@PreAuthorize` annotations, to remain consistent with the existing project style (which has no annotation-based authorization yet). |
| A-09 | The `User.role` field remains a plain `String`. No enum refactoring is performed as part of this feature. |
| A-10 | MySQL is the only supported database. Schema is managed by `ddl-auto=update`. |
