# RED404 — Real-Time Emergency Blood Rescue Network

**RED404** is a full-stack emergency blood donation and hospital dispatch platform that connects verified hospitals, voluntary blood donors, and public blood banks in real time. It features Haversine distance-zone matching, live blood inventory management, pre-donation clinical screening, a bilingual UI (English / Hindi), and a multilingual tool-calling AI Emergency Assistant for hospital staff.

- **Live Deployment:** https://bloodred404.onrender.com *(Free Render Web Service — may take ~20–30s on cold start after 15 min inactivity)*
- **Health Check:** https://bloodred404.onrender.com/api/health

---

## Screenshots

### Landing & Live Network Stats
![RED404 Landing Page](docs/screenshots/home-hero.png)

### Hospital Dashboard & AI Emergency Assistant
| Hospital Command Dashboard | AI Emergency Assistant (Tool-Calling) |
|---|---|
| ![Hospital Dashboard](docs/screenshots/hospital-dashboard.png) | ![RED404 AI Assistant](docs/screenshots/hospital-ai-assistant.png) |

### Blood Inventory & Clinical Check-in
| Blood Inventory Management | Donor Check-in & Vitals Screening |
|---|---|
| ![Blood Inventory](docs/screenshots/hospital-inventory.png) | ![Donor Check-in](docs/screenshots/hospital-checkin.png) |

### Super Admin Console
![Super Admin Portal](docs/screenshots/admin-portal.png)

---

## Key Features

### 1. Public Portal & Real-Time Blood Bank Directory
- **Live Platform Metrics:** Displays registered donors, verified partner hospitals, and recorded donations from MySQL/TiDB (`PlatformMetricsService`).
- **Verified Blood Bank Directory (`blood-banks.html`):** Filter partner hospitals by State/UT, City/District, Hospital Name/PIN code, Blood Group, or geolocation (`Near me`).
- **Donor Availability Search & Eligibility Checker:** Check blood group compatibility (`BloodCompatibilityUtil`) and pre-screening eligibility rules (`eligibility-checker.html`).
- **Bilingual Support (`i18n.js`):** Instant English / Hindi (`EN` / `HI`) toggle across public pages.

### 2. Hospital Command Portal
- **Dashboard (`hospital-dashboard.html`):** Real-time stock units, critical/low group alerts, active emergency requests, expiring blood bags (within 3 days), and today's scheduled check-ins.
- **Haversine Proximity Matching (`DistanceCalculator.java`):** Ranks exact and compatible donors across distance zones (`5 km` Critical, `10 km` High, `20 km` Medium, `50 km` Low) with acceptance-reliability indicators.
- **Direct Emergency Dispatch & Timeline:** Broadcast requests to nearby donors, track acceptance/arrival status, and inspect full request ledgers.
- **Inventory & Donation Drives (`StockService.java`):** Track all 8 blood groups, manage unit levels, monitor component storage, and plan community blood drives.
- **Clinical Check-in Screening:** Scan donor QR / Smart ID (`DNR-...`), verify donation gap eligibility (`DonorEligibilityService`), record vitals (weight, hemoglobin, BP, pulse, temperature), and approve or defer donations.

### 3. RED404 Hospital AI Emergency Assistant
- **Tool-Calling LLM Agent (`HospitalAssistantChatService.java`, `HospitalAssistantService.java`):** Supports **Groq** (`GROQ_API_KEY`) and **Google Gemini** (`GEMINI_API_KEY`) with deterministic fallback so hospital staff always get fast answers.
- **Multilingual Understanding:** Understands and responds naturally in **English**, **Hindi (Devanagari)**, and **Hinglish (Roman Hindi)**.
- **Live Scoped Hospital Tools:**
  - `find_nearby_donors` (blood group optional, Haversine radius search, acceptance reliability)
  - `get_hospital_blood_stock` (live stock units, deficit groups, expiring bags)
  - `get_active_requests` & `get_today_checkins`
  - `get_hospital_summary`
  - `prepare_or_send_donor_request` (one-click `Send Request` donor cards directly inside chat)

### 4. Donor Portal
- **Multi-Step Registration & Smart Donor Card (`donor-register.html`, `donor-profile.html`):** Unique `DNR-...` ID, QR pass, PDF certificate support (`PdfCertificateGenerator`), and privacy-preserving public search opt-in.
- **Emergency Alerts & Navigation (`donor-alerts.html`, `donor-route.html`):** View nearby hospital SOS requests, accept/decline, and inspect travel estimates and routes.
- **Donation History & Health Records (`my-donations.html`, `donation-history.html`):** Track completed donations, next eligible date, and past vitals checks.

### 5. Super Admin Console (`admin-portal.html`)
- **Stealth Level-0 Authentication:** Authenticated via `/api/admin/stealth-auth` with `RED404_ADMIN_SECRET` and optional 2FA.
- **Hospital Verification Workflow:** Review submitted applications, preview signed registration/license documents (`DocumentStorageService`), approve, request info, or suspend hospitals.
- **Donor Directory & Audit Logs:** Paginated directory with masked PII, audit-logged reveal controls, session management, feedback/issue triage, and live DB health telemetry.

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 17, Spring Boot `3.2.5` (Web, JDBC), HikariCP, Spring Security Crypto (BCrypt), Jackson, Gson |
| **Database** | MySQL 8.x / **TiDB Cloud Serverless** (`mysql-connector-j`) with automatic embedded **H2 (MySQL-mode)** fallback |
| **Frontend** | HTML5, CSS3, Vanilla JavaScript (ES6+), OpenStreetMap / Leaflet tile config, Server-Sent Events (SSE) |
| **AI Agent** | Groq OpenAI-compatible API / Google Gemini API with server-side function calling |
| **Email & Security** | Brevo SMTP/API (`EMAIL_MODE=log \| live`), sliding-window rate limiting (`RateLimitService`), AES-GCM encryption helpers |
| **Deployment** | Multi-stage Docker (`maven:3.9-eclipse-temurin-21` → `eclipse-temurin:21-jre-alpine`), Render Blueprint (`render.yaml`) |

---

## Project Structure

```text
Red404_projectt_firstOne/
├── Dockerfile                          # Multi-stage build tuned for 512MB cloud containers
├── render.yaml                         # Render Blueprint (Docker Web Service + /api/health check)
├── pom.xml                             # Maven parent POM (Java 17, Spring Boot 3.2.5)
├── .env.example                        # Environment variable template
├── docs/
│   ├── BACKUP_AND_RESTORE.md           # MySQL backup & restore SOP
│   └── screenshots/                    # UI screenshots used in README
└── backend/
    ├── pom.xml                         # Backend module dependencies & RED404.jar packaging
    ├── scripts/                        # PowerShell DB backup & restore scripts
    └── src/
        ├── main/
        │   ├── java/com/red404/
        │   │   ├── config/             # DynamicDataSourceConfig (MySQL/TiDB SSL + H2 fallback), DatabaseSchemaMigrator, EnvConfig
        │   │   ├── controller/         # REST APIs (/api/auth, /api/donors, /api/hospitals, /api/requests, /api/admin, /api/hospital/assistant, /api/system, /api/health)
        │   │   ├── dao/                # JDBC Data Access Objects
        │   │   ├── model/              # Domain models & ApiResponse wrapper
        │   │   ├── service/            # Assistant chat/tools, eligibility, metrics, search, rate limiting, stock, verification
        │   │   └── util/               # Haversine DistanceCalculator, BloodCompatibilityUtil, BCrypt, AES-GCM, PDF generator
        │   └── resources/
        │       ├── application.properties
        │       ├── schema.sql          # Auto-initialized database schema
        │       └── static/             # Frontend HTML, CSS, and JS modules
        └── test/java/com/red404/       # Unit & verification tests
```

---

## Core API Endpoints

| Base Route | Purpose |
|---|---|
| `/api/health` | Service, JVM memory, and database connectivity health check |
| `/api/system` · `/api/stats` | National blood stock (JSON + SSE stream), donation gap config, map config, DB diagnostics (`/db-info`) |
| `/api/auth` | Session validation (`/me`), login state, and logout |
| `/api/donors` · `/api/donor` | Donor registration, login, profile, availability, public search, platform stats |
| `/api/hospitals` · `/api/hospital` | Hospital onboarding, login, inventory, requests, check-ins, drives, analytics |
| `/api/requests` · `/api/blood-requests` | Blood request lifecycle, donor matching, acceptance/arrival tracking |
| `/api/hospital/assistant` · `/api/assistant` | AI Assistant status, chat agent loop, and scoped hospital tool endpoints |
| `/api/admin` | Super Admin stealth auth, donor/hospital management, document streaming, logs, health telemetry |
| `/api/settings` | User notifications, active sessions, feedback, issue reports, account deletion |

---

## Running Locally

### Prerequisites
- **Java 17+** (or 21)
- **Maven 3.9+**
- **MySQL 8.x** (optional — if MySQL is unavailable locally, `DynamicDataSourceConfig` automatically starts an embedded persistent **H2** database in MySQL compatibility mode)

### Steps
1. **Clone the repository:**
   ```bash
   git clone https://github.com/Ankit-KDs/BloodRed404.git
   cd BloodRed404
   ```

2. **Configure environment variables:**
   Copy `.env.example` to `.env` and fill in your values:
   ```bash
   cp .env.example .env
   ```
   Key variables:
   - `PORT=8080`
   - `MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, `MYSQLPASSWORD` *(or `DATABASE_URL` / `MYSQL_URL`)*
   - `GROQ_API_KEY` and/or `GEMINI_API_KEY` *(for the Hospital AI Assistant)*
   - `RED404_ADMIN_SECRET` *(required when `ENVIRONMENT=production`)*
   - `APP_BASE_URL` *(HTTPS URL when `ENVIRONMENT=production`; auto-falls back to `RENDER_EXTERNAL_URL` on Render)*

3. **Run unit tests:**
   ```bash
   mvn clean test -f backend/pom.xml
   ```

4. **Start the application:**
   ```bash
   mvn spring-boot:run -f backend/pom.xml
   ```
   Open **http://localhost:8080** in your browser.

---

## Cloud Deployment (Render + TiDB Cloud)

The repository includes a ready-to-deploy [`Dockerfile`](Dockerfile) and [`render.yaml`](render.yaml):
1. Create a free MySQL-compatible cluster on **TiDB Cloud Starter** (`port 4000`, TLS/SSL auto-detected by `DynamicDataSourceConfig`).
2. Create a **Blueprint** or **Docker Web Service** on **Render** connected to this repository (`healthCheckPath: /api/health`).
3. Add `MYSQLHOST`, `MYSQLPORT=4000`, `MYSQLDATABASE`, `MYSQLUSER`, `MYSQLPASSWORD`, `GROQ_API_KEY` / `GEMINI_API_KEY`, and `RED404_ADMIN_SECRET` in Render's **Environment** settings.

---

## License & Disclaimer

Built for educational, emergency coordination prototyping, and portfolio demonstration purposes. Clinical counts and AI assistant suggestions are informational estimates — medical staff make the final clinical decision.
