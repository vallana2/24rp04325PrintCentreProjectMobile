# Prompt (paste into any AI coding assistant)

You are a senior Android + PHP developer. Build the "Campus Print Centre" integrated situation.

**Scenario:** Staff members submit print jobs from an Android app and track them; one print operator processes them.
Each job: document title, page count, number of copies, print mode (black_and_white | colour), one uploaded PDF.

**Backend (PHP + MySQL, hosted on AwardSpace – no localhost/IP URLs):**
- Single `api.php` returning JSON: login, list (active/history), get, create, update, cancel, status, file (secured PDF download), register.
- Tables exactly per ERD: `users(user_id PK, full_name, username UK, password_hash, role ENUM(staff_requester, print_operator))` and
  `print_requests(request_id PK, requester_id FK->users, document_title, page_count, copies, print_mode ENUM, file_path, status ENUM(pending,in_progress,ready), created_at, deleted_at NULL)`.
- Exactly two seeded accounts (one per role), bcrypt password hashes.
- Requester: submit job with PDF (starts Pending), view own jobs, edit and cancel own PENDING jobs only.
- Operator: view active jobs with requester names, open PDFs, move Pending -> In Progress -> Ready (only forward, only that order), view cancelled jobs in a separate history list, register a staff requester.
- Cancel = set `deleted_at` (soft delete). Keep row, file and relationship; exclude from active lists; show as "Cancelled" in history. No hard deletes, no cascading deletes.
- Enforce ownership and role permissions on the server; a requester can never mark Ready. Validate input and PDF (magic bytes %PDF, size limit). Store files outside direct web access (.htaccess deny) and serve through the API.

**Android (Java + XML, Android Studio, minSdk 24):**
- One LoginActivity and one role-based DashboardActivity shared by both roles (show only allowed actions).
- JobListActivity, JobFormActivity (new/edit, PDF picker via ACTION_OPEN_DOCUMENT, validation, confirmation dialog), JobDetailActivity (status + actions), RegisterActivity.
- Multipart PDF upload to the hosted API with HttpURLConnection, parse JSON, refresh lists after changes, show a clear error when the server cannot be reached.
- No localhost/IP URLs. Put the base URL in one Config class.

**Deliver:** complete Android Studio project, api.php, MySQL export, ERD, requirements.txt with both credentials, and short step-by-step run/deploy instructions. Keep code simple, commented, and runnable without extra libraries.
