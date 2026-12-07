# Campus Print Centre

OPEN THIS WHOLE FOLDER in Android Studio (File > Open). Gradle syncs automatically.

Folders:
- app/        Android app (Java + XML)
- backend/    api.php + uploads/  (PHP API)
- database/   print_centre.sql    (MySQL export)
- docs/       ERD.png, prompt

## Testing with XAMPP
1. phpMyAdmin: create database print_centre, import database/print_centre.sql
2. Copy backend/api.php and backend/uploads to C:\xampp\htdocs\printcentre\
3. Browser check: http://localhost/printcentre/api.php
4. app/.../Config.java BASE_URL = http://10.0.2.2/printcentre/api.php (emulator)

## Final submission
Host backend on AwardSpace, set BASE_URL to the hosted https URL, rebuild APK,
and add the URL to requirements.txt.

Accounts: requester1 / Request@123   operator1 / Operator@123
