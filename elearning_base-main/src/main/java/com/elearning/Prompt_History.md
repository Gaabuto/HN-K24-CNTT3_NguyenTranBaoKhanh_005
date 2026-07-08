Analyze the entire Spring Boot project before making any changes.

Read every package including:

- entities
- repositories
- services
- controllers
- security
- advice
- exceptions

Understand:

- current business flow
- authentication
- authorization
- entity relationships
- coding style
- package naming
- project architecture

Then create a short analysis.

Do NOT modify any file.

Do NOT generate any code.

Wait for the next instruction.



Based on the current project architecture, design the new Certificate feature.

Do NOT write Java code yet.

Design only the data model.

Requirements:

- Certificate belongs to one User.
- Certificate belongs to one Course.
- Certificate has a unique certificateCode.
- Certificate expires exactly 1 year after issueDate.
- Certificate can be revoked.
- Certificate stores revokedDate.
- Certificate stores status.

Explain:

- fields
- relationships
- constraints
- why each field exists

Return the design only.

Now create SRS.md.

Use the previous analysis.

The document must include:

# Project Overview

# Existing System

# Functional Requirements

# Data Design

# Entity Relationship

# REST API Design

# Lookup Algorithm

# Authorization

# Business Rules

# Error Cases

# Assumptions

Write professional Markdown.

Do not generate Java code.


The SRS.md has already been completed.

Now implement the data model according to the SRS.

Requirements:
- Read SRS.md before coding.
- Reuse the existing project architecture and coding style.
- Create the new Entity classes using JPA annotations.
- Create the corresponding Repository interfaces.
- Define all relationships correctly (OneToOne, OneToMany, ManyToOne, etc.).
- Add appropriate constraints and validation annotations.
- Do not modify unrelated files.
- Explain every created file before generating the code.

The Entity and Repository implementation has been completed.

Now implement the Service layer according to SRS.md.

Before writing any code:

1. Read SRS.md completely.
2. Review the newly created Entity and Repository classes.
3. Inspect the existing Service layer and coding style.
4. Reuse existing services, exceptions, DTOs, utilities, ApiResponse, and coding conventions whenever possible.
5. Do not duplicate existing business logic.

Implement all business logic required by the SRS.

The Service layer must support:

1. Issue Certificate
   - Validate all required input.
   - Generate a unique certificate code if required by the SRS.
   - Set issueDate to the current date.
   - Automatically calculate expiredDate = issueDate + 1 year.
   - Initialize the certificate as active (not revoked).
   - Persist the certificate.

2. Revoke Certificate
   - Find the certificate.
   - If it does not exist, throw the appropriate business exception.
   - Prevent duplicate revocation.
   - Update the certificate status.
   - Store revokedDate.
   - Save the changes.

3. Lookup Certificate
   The validation order must be exactly:

   Step 1: Find the certificate by certificate code.
   Step 2: If not found, return the appropriate business exception.
   Step 3: If revoked, return the appropriate business exception.
   Step 4: If expired, return the appropriate business exception.
   Step 5: Otherwise return the certificate information.

Requirements:

- Keep business logic inside the Service layer only.
- Use @Transactional where appropriate.
- Reuse existing exceptions if available.
- Create new exceptions only if necessary.
- Do not generate Controller or Security code yet.
- Do not modify unrelated files.

Before generating code, explain:
- Which files will be created or modified.
- Why each file is required.

After generating the code, review your implementation against SRS.md and automatically fix any inconsistencies.

The Service layer has been completed.

Now implement the Controller and DTO layer according to SRS.md.

Before writing any code:

1. Read SRS.md completely.
2. Review the existing Controllers, DTOs, ApiResponse classes, and coding conventions.
3. Reuse the existing response format, validation annotations, and package structure.
4. Do not duplicate existing DTOs or utility classes.

Implement all Controllers and DTOs required for the Certificate feature.

Requirements:

Create all necessary Request DTOs and Response DTOs.

Create the REST APIs defined in SRS.md, including:

- Issue Certificate
- Revoke Certificate
- Lookup Certificate

Controller requirements:

- Keep controllers thin.
- Delegate all business logic to the Service layer.
- Use ResponseEntity.
- Validate request bodies using @Valid where appropriate.
- Follow the existing REST API style and naming conventions.
- Return the project's standard response format.
- Do not implement business logic inside controllers.

DTO requirements:

- Include only the necessary fields.
- Use validation annotations where appropriate.
- Keep DTOs separate from Entity classes.

Do not modify unrelated files.

Before generating code, explain:
- Which Controller classes will be created or modified.
- Which DTO classes will be created.
- Why each class is needed.

After generating the code, review it against SRS.md and automatically fix any inconsistencies.

The Controller and DTO implementation has been completed.

Now complete all remaining requirements of Assignment Task 2 and Task 3.

Before making any changes:

- Read SRS.md.
- Review the current project implementation.
- Compare the implementation with every requirement in SRS.md.
- Reuse the existing architecture, coding style, ApiResponse, BusinessException, and Spring Security configuration.

========================
Task 2
========================

Complete any remaining implementation required by Task 2.

Verify that:

- All required Entities have been implemented.
- All required Repositories have been implemented.
- The Service layer fully implements the business rules.
- The Controllers expose all required REST APIs.
- Authorization matches the SRS.

Verify that the Certificate Lookup API strictly follows this order:

1. Find certificate.
2. If not found -> CertificateNotFoundException.
3. If revoked -> CertificateRevokedException.
4. If expired -> CertificateExpiredException.
5. Otherwise return a successful response.

Fix anything that does not follow the SRS.

========================
Task 3
========================

Optimize the project.

Review the entire codebase and fix:

- syntax errors
- missing imports
- dependency injection issues
- incorrect JPA mappings
- obvious runtime issues
- duplicated logic where safe to refactor

Update or create GlobalExceptionHandler.

Handle:

- CertificateNotFoundException
- CertificateRevokedException
- CertificateExpiredException
- BusinessException (if used)

Return appropriate HTTP status codes using the project's existing response format.

========================
Final Verification
========================

After implementation, compare the entire project against SRS.md.

Generate a checklist showing:

✔ Completed
⚠ Needs Review
✘ Missing

If any assignment requirement is still missing, implement it automatically before finishing.

Do not modify unrelated modules.
Keep the existing architecture and coding style.

Act as a Senior Java Reviewer and course instructor.

Review the entire project and compare it against the assignment requirements and SRS.md.

Do not assume the implementation is correct.

Perform a complete verification.

====================================
Task 1
====================================

Verify:

- SRS.md exists.
- Data Design is complete.
- Entity relationships match the implementation.
- API Design matches the implemented APIs.
- Authorization section matches Spring Security.
- Lookup Algorithm matches the implemented business logic.

====================================
Task 2
====================================

Verify:

- All required Entities exist.
- All required Repositories exist.
- All required DTOs exist.
- All required Services exist.
- All required Controllers exist.
- Business logic follows the SRS.
- Certificate expiration is calculated correctly.
- Certificate revocation works correctly.
- Certificate lookup follows the required validation order.

====================================
Task 3
====================================

Verify:

- GlobalExceptionHandler is implemented correctly.
- Appropriate HTTP status codes are returned.
- Exception responses follow the project's response format.
- No missing imports.
- No syntax errors.
- No dependency injection problems.
- No incorrect JPA mappings.
- No obvious runtime issues.

====================================
Self Review
====================================

Review the implementation using:

- Clean Code
- SOLID Principles
- Spring Boot Best Practices
- Spring Security Best Practices
- JPA Best Practices

Automatically fix any safe issues.

Do not modify unrelated modules.

====================================
Final Report
====================================

Generate a checklist:

✔ Completed

⚠ Needs Improvement

✘ Missing

List every modified file.

Confirm whether the project is ready for submission.

If any assignment requirement is still missing, implement it automatically before finishing.
