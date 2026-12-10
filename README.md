# SmartDocs — AI-Powered Invoice Review

A small invoice-processing application that extracts structured information from PDF invoices and applies deterministic checks to help a clerk decide what needs attention before approval.

> **Important:** AI extraction is not a substitute for human approval. Extracted values can be wrong or incomplete, so the application is designed to expose validation findings and keep approval as a deliberate human action.

## Contents

- [Problem and solution](#problem-and-solution)
- [Features](#features)
- [Technology stack](#technology-stack)
- [How it works](#how-it-works)
- [Design choices](#design-choices)
- [Getting started](#getting-started)
- [API overview](#api-overview)
- [Questions and assumptions](#questions-and-assumptions)
- [Verification log](#verification-log)
- [Known limitations and future improvements](#known-limitations-and-future-improvements)
- [Use of AI tools](#use-of-ai-tools)

## Problem and solution

The council's accounts team receives a high volume of supplier invoices and currently re-enters invoice details manually. This creates avoidable data-entry errors and the risk of duplicate payments.

SmartDocs accepts a PDF invoice, extracts its text, uses Google's Gemini model to convert that text into structured invoice data, and runs application-side checks. A clerk can inspect the extracted invoice and decide whether it should be approved or rejected.

The intended outcome is **assisted invoice review**, not automatic payment or unconditional approval.

## Features

- Upload PDF invoices through a web interface.
- Reject empty, incorrectly named, unreadable, password-protected, or oversized PDF uploads.
- Enforce a 10 MB PDF upload limit.
- Extract embedded PDF text using Apache PDFBox.
- Use Gemini through Spring AI to extract:
  - Vendor name
  - Invoice number
  - Invoice date and due date
  - Currency
  - Subtotal, tax, and total
  - Line-item descriptions, quantities, unit prices, and amounts
- Validate required fields, currency, non-negative monetary values, line-item values, and arithmetic consistency.
- Identify a possible duplicate by matching vendor name and invoice number against previously approved invoices.
- Return validation findings so the clerk can identify information that needs attention.
- Allow an invoice to be approved with the clerk-reviewed invoice data or rejected.
- Persist approved invoices and their line items in MySQL.

Validation outcomes are represented as:
- `VALID` — no validation findings were raised.
- `REQUIRES_REVIEW` — warning-level findings need a human check.
- `INVALID` — one or more error-level findings were raised.

A duplicate is reported separately from the validation status and should be treated as a reason not to proceed without investigation.

## Technology stack

| Area | Technology |
|---|---|
| Frontend | React 19, Vite |
| Backend | Java 21, Spring Boot 4.2 |
| AI extraction | Spring AI, Google Gemini (`gemini-3.1-flash-lite`) |
| PDF text extraction | Apache PDFBox 3 |
| Persistence | MySQL 8, Spring Data JPA |
| Schema management | Flyway |
| Build | Maven |
| Local database | Docker Compose |

## How it works

1. **Upload:** The frontend sends the selected PDF as multipart form data to `POST /api/invoices/upload`.
2. **File checks:** The backend checks that a file exists, is non-empty, has a `.pdf` filename, and is no larger than 10 MB. PDFBox then attempts to open it.
3. **Text extraction:** PDFBox extracts embedded text from the PDF.
4. **AI extraction:** The extracted text is sent to Gemini with instructions to return only information present in the invoice, use `null` for missing values, preserve currency and numbers, and avoid calculating missing amounts.
5. **Duplicate check:** The backend checks whether an approved invoice already exists with the same vendor name and invoice number.
6. **Validation:** Non-duplicate results are checked by deterministic Java validation rules.
7. **Human review:** The frontend retrieves the pending review data using the ID returned by the upload endpoint. The clerk inspects the extracted fields and validation findings, then chooses to approve or reject.
8. **Persistence:** On approval, the clerk-submitted invoice data and its line items are saved to MySQL. Rejection discards the pending review item.

### Validation checks

The backend currently checks:

- Vendor name and total amount are present.
- Currency is a recognized ISO 4217 currency code.
- Subtotal, tax, and total are not negative.
- Due date does not precede invoice date.
- Subtotal plus tax matches the invoice total when all three values are present.
- Each line item has a description, positive quantity, non-negative unit price, and non-negative amount.
- Quantity multiplied by unit price matches the line amount, allowing for two-decimal rounding.

Arithmetic differences and missing line items are warnings rather than proof of fraud or proof that an invoice is invalid. Discounts, shipping, rounding, and other invoice-specific adjustments may explain a difference.

## Design choices

### Separate extraction from validation

Gemini is used to interpret invoice text, but important business checks are implemented in Java. This keeps arithmetic and required-field checks predictable and testable instead of asking the model to decide whether an invoice is safe.

### Ask the model not to fill gaps

The extraction prompt instructs Gemini to extract only information present in the document, return `null` for unavailable fields, preserve original currency and numerical values, and not calculate missing amounts. This reduces the risk of plausible but invented values. It does not eliminate extraction errors.

### Human approval remains explicit

The application does not automatically approve invoices after extraction. The review endpoint returns the extracted data, duplicate flag, validation status, and validation findings. Approval is a separate request.

### Store only approved invoices

Pending extraction results are held temporarily for the review step. Approved invoice headers and line items are persisted in MySQL. This keeps unapproved extraction results separate from the approved invoice records in the current prototype.

### Use database migrations

Flyway manages the database schema. Hibernate is configured with `ddl-auto=validate`, so the application checks that the schema matches the entity mappings rather than silently generating or changing tables at startup.

## Getting started

### Prerequisites

- Java 21
- Node.js and npm
- Docker Desktop (or Docker Engine with Docker Compose)
- A Google Gemini API key

### 1. Configure backend environment variables

Create a file named `backend/.env` (do not commit this file) with the following values:

```dotenv
MYSQL_ROOT_PASSWORD=replace_with_a_strong_local_password
MYSQL_USER=smartdocs_user
MYSQL_PASSWORD=replace_with_a_strong_local_password
GOOGLE_API_KEY=your_google_gemini_api_key
```

The backend reads `MYSQL_USER`, `MYSQL_PASSWORD`, and `GOOGLE_API_KEY` from the environment. Docker Compose uses the MySQL variables to initialize the local database.

### 2. Start the backend and database

From the repository root:

```bash
cd backend
./mvnw spring-boot:run
```

On Windows PowerShell or Command Prompt:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

The Spring Boot Docker Compose integration starts the MySQL service defined in `backend/docker-compose.yaml`. The database is exposed on port `3306`; Flyway applies the migrations at application startup.

The backend runs on `http://localhost:8080` by default.

If your environment does not automatically load `backend/.env` for Spring Boot, export the variables in your terminal before starting the application. Docker Compose reads the `.env` file in its project directory.

### 3. Start the frontend

Open another terminal:

```bash
cd frontend
npm install
npm run dev
```

Open the local URL printed by Vite (normally `http://localhost:5173`).

The current frontend API base URL is configured in `frontend/src/App.jsx`. For local development it points to `http://localhost:8080/api/invoices`. Update this value for a deployed backend, or move it to a Vite environment variable before deployment.

### 4. Build and test

Backend tests:

```bash
cd backend
./mvnw test
```

Windows:

```powershell
cd backend
.\mvnw.cmd test
```

Frontend production build:

```bash
cd frontend
npm run build
```

Frontend lint:

```bash
cd frontend
npm run lint
```

## API overview

Base path: `/api/invoices`

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/upload` | Upload and process a PDF; returns a pending review ID |
| `GET` | `/{id}` | Retrieve extracted invoice data and review findings |
| `POST` | `/{id}/approve` | Submit clerk-reviewed invoice data for persistence |
| `POST` | `/{id}/reject` | Reject and discard the pending review item |

For upload, send `multipart/form-data` with the file field named `file`.

The approval request body uses the `InvoiceApprovalRequest` DTO. See `backend/src/main/java/com/smartdocs/backend/dtos/review/InvoiceApprovalRequest.java` for the exact request shape.

Example upload response:

```json
{
  "id": "generated-review-id",
  "message": "Invoice processed successfully"
}
```

## Questions and assumptions

The following are the questions I would ask the council before using this tool with real supplier invoices. The prototype proceeds with the assumptions listed alongside them.

| Question for the council | Assumption used in this prototype |
|---|---|
| Which invoice formats must be supported: digitally generated PDFs, scanned PDFs, photographs, or all of these? | PDF files only. The current extraction path reads embedded PDF text; OCR for image-only scans is not implemented. |
| Which languages, date formats, and currencies appear on supplier invoices? | The model is asked to return dates in ISO `yyyy-MM-dd` format and preserve currency. The validation layer expects a recognized ISO 4217 currency code. |
| What fields are mandatory for an invoice to be considered for approval? | Vendor name and total amount are required. Other missing or inconsistent data is surfaced through validation findings. |
| How should tax, discounts, shipping, credits, and rounding be handled? | The prototype checks `subtotal + tax = total` when all values are present, but reports a warning rather than assuming every invoice follows that simple formula. |
| What defines a duplicate: supplier plus invoice number, amount, date, purchase order, or a combination? | A duplicate is currently a match on vendor name and invoice number against approved records. |
| Should possible duplicates be blocked, escalated, or allowed with an override and audit reason? | A duplicate is flagged for human investigation. A production workflow needs an explicit duplicate override policy. |
| What is the council's approval workflow and who is authorized to approve or reject? | The prototype exposes approval and rejection actions but does not implement user accounts, roles, or authorization. |
| Must the original PDF be retained, and for how long? | The prototype does not retain the uploaded PDF after processing. Retention requirements need to be agreed before production use. |
| What audit information is required (reviewer, timestamps, edits, reasons, previous values)? | A full audit trail is not implemented. This prototype focuses on extraction, review, and persistence of approved invoice data. |
| What systems must receive approved invoices? | Approved records are stored in the local MySQL database; no council payment-system integration is assumed. |
| What are the council's data residency, privacy, and AI-provider requirements? | Invoice text is sent to Google's Gemini service for extraction. This must be reviewed and approved by the council before real or sensitive supplier data is used. |
| What are expected volumes, response-time targets, and availability requirements? | This is a single-instance prototype, not a load-tested production service. |
| What should happen when the AI provider is unavailable, rate-limited, or returns malformed output? | Processing fails and the user receives an error; a production system should add retry policy, monitoring, and a manual-entry fallback. |

## Verification log

The assessment asks for at least five test invoices, including messy examples, and a record of what the application got wrong and how each result was checked.

**Do not treat this section as completed until the test PDFs have actually been run through the application and the observed results have been recorded.** The table below is a run log to fill in; expected values are test intentions, not claimed application results.

| # | Test invoice / scenario | What this case is intended to test | Observed extraction and validation result | What was wrong or missed | How the result was checked |
|---|---|---|---|---|---|
| 1 | Clean digital invoice | Standard vendor, invoice number, dates, line items, subtotal, tax, and total | **Pending execution** | Pending | Compare every extracted field and calculation against the source PDF. |
| 2 | Invoice with multiple line items | Completeness and accuracy of line-item extraction | **Pending execution** | Pending | Count source line items and compare descriptions, quantities, unit prices, and amounts. |
| 3 | Messy layout / irregular spacing | Resilience to unusual text layout and spacing | **Pending execution** | Pending | Compare extracted text and structured fields with the visible PDF. |
| 4 | Missing or unclear field(s) | Whether unavailable values remain null and trigger review findings | **Pending execution** | Pending | Confirm the source does not contain the field and inspect the returned validation findings. |
| 5 | Arithmetic mismatch | Total and line-item consistency warnings | **Pending execution** | Pending | Recalculate line amounts and subtotal/tax/total manually from the source invoice. |
| 6 | Duplicate of an already approved invoice | Duplicate detection using vendor name and invoice number | **Pending execution** | Pending | Approve the first invoice, upload the duplicate, and confirm the duplicate flag is returned. |
| 7 | Scanned/image-only PDF (if available) | Current text extraction limitation | **Expected limitation; verify** | OCR is not implemented, so embedded text may be empty or insufficient. | Inspect whether the PDF contains selectable text and compare with the extraction outcome. |

### How to record a test

For each test, retain the test PDF and record:
1. The expected values read directly from the source document.
2. The values returned by the application.
3. The validation status, duplicate flag, and each warning/error.
4. Any discrepancy, including a field that was omitted or incorrectly extracted.
5. The manual check used to establish the correct value.

Use synthetic or appropriately redacted invoices. Do not commit real supplier invoices or personal/financial information to a public repository.

## Known limitations and future improvements

- **No OCR:** PDFBox extracts embedded text. Image-only scanned invoices are not reliably supported yet.
- **Temporary review storage:** Pending review data is held in an in-memory `ConcurrentHashMap`. A restart loses pending reviews, and multiple application instances do not share pending review state.
- **Duplicate matching is basic:** It uses exact vendor-name and invoice-number matching against approved invoices. Variations in supplier naming, punctuation, or invoice-number formatting can bypass detection; false positives are also possible.
- **No authentication or authorization:** The prototype does not distinguish clerks, approvers, and administrators.
- **No audit trail:** Reviewer identity, edits, approval timestamps, and rejection reasons are not fully recorded.
- **No original-document retention:** The uploaded PDF is not stored as an auditable attachment.
- **AI output is fallible:** Gemini may omit, misread, or incorrectly interpret text. Validation catches some inconsistencies, not all extraction errors.
- **External AI processing:** Invoice text is sent to Google's Gemini API. Production use requires a privacy, security, contractual, and data-residency review.
- **No payment-system integration:** Approved data is saved in MySQL only.
- **No production deployment claim:** Add the live application URL or a short screen recording here once it is available and tested.
- **Frontend configuration:** The API URL is currently hard-coded for local development and must be externalized/configured for deployment.
- **Operational hardening is outstanding:** Production use would need structured logging, monitoring, rate limiting, stronger error handling, backup/restore, retention controls, and load/security testing.

Potential next steps are OCR support, persistent pending-review records, role-based access control, audit history, configurable duplicate matching, and integration with the council's finance system.

## Use of AI tools

AI assistance was used during development for implementation support, debugging, and refining the application workflow. The core design decisions, integration, code review, and responsibility for the submitted implementation remain with the author.

The application itself uses Google's Gemini model via Spring AI to extract structured invoice data from PDF text. The extraction prompt explicitly instructs the model not to invent missing values or calculate amounts that are absent from the source.

Before submission, update this section with the exact tools used (for example, ChatGPT or an IDE coding assistant), what they helped with, and which generated suggestions were reviewed, changed, or rejected. Be transparent about the extent of assistance.

---

## Submission details

- **GitHub repository:** [Add repository URL]
- **Live application:** [Add deployed URL, or state that a screen recording is provided]
- **Screen recording:** [Add link if deployment is unavailable]
- **Verification evidence:** [Add link to the completed test log or screenshots]

