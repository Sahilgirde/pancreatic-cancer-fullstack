# Pancreatic Cancer Detection System — Full Stack Java Edition

A production-structured **Full Stack Java Developer** medical AI application that upgrades the standalone Python/Tkinter pancreatic cancer detector into a multi-tier web architecture:

- **Frontend:** React 18 + TypeScript + Vite (`frontend/`, port `5173`)
- **Backend API:** Java 21 + Spring Boot 3.5 + Spring Data JPA + Spring Security (HS256 JWT) + OpenPDF + Swagger/OpenAPI (`backend/`, port `8080`)
- **Database:** MySQL 8.0 (`database/schema.sql` & `docker-compose.yml`, plus an H2 `dev` profile)
- **AI/ML Inference Microservice:** Python REST API (`ai-service/`, port `8000`) serving the trained **PyTorch ResNet18 + PennyLane Quantum Layer** (`../cancer_detection/models/medical_grade_model.pth`) and CT scan validation.

> For a complete 0-to-end architecture walkthrough, Mermaid diagrams, file-by-file breakdown, and interview Q&A, see [INTERVIEW_AND_ARCHITECTURE_GUIDE.md](./INTERVIEW_AND_ARCHITECTURE_GUIDE.md).

---

## System Architecture

```
React SPA (Vite :5173)
       │  REST + Bearer JWT (/api/* proxied to 127.0.0.1:8080)
       ▼
Spring Boot 3.5 API (:8080) ───► MySQL 8.0 (:3306 / pancreatic_ai_db)
       │                     └──► Local Storage (./uploads/scans)
       │  REST / JSON (Base64 CT image)
       ▼
Python AI Microservice (:8000) ───► PyTorch ResNet18 + PennyLane Quantum Layer (.pth)
```

---

## 0. Prerequisites & Environment Check

Make sure the following tools are installed on your machine:

| Tool | Required Version | Verification Command |
|---|---|---|
| **Java (JDK)** | `21` | `java -version` |
| **Apache Maven** | `3.9+` | `mvn -version` |
| **Node.js & npm** | Node `20+` | `node -v` and `npm -v` |
| **MySQL** | `8.0` (or Docker) | `mysql --version` (or MySQL Windows Service running on port `3306`) |
| **Python** | `3.10–3.12` | Existing `..\cancer_detection\.venv\Scripts\python.exe` (includes PyTorch & PennyLane) |

Verify your repository layout has both folders side-by-side:
```text
e:\project\dd\
├── cancer_detection\               # Original Python project + trained .pth weights & Dataset
└── pancreatic-cancer-fullstack\    # This Full Stack Java project
```

---

## Step 1: Database Setup (MySQL 8.0)

Choose **one** of the three options below:

### Option A — Local MySQL 8.0 Server (Recommended)
1. Ensure the **MySQL80** Windows service is running (port `3306`).
2. Create the database schema (optional, since Spring Boot also sets `createDatabaseIfNotExist=true` and `ddl-auto: update`):
   ```sql
   SOURCE database/schema.sql;
   ```
3. Configure your MySQL username and password using environment variables (or update `backend/src/main/resources/application.yml`):
   ```powershell
   $env:DB_USERNAME = "root"
   $env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
   ```

### Option B — Docker Compose (MySQL 8.0 Container)
```powershell
cd e:\project\dd\pancreatic-cancer-fullstack
docker compose up -d
```
*(Uses `MYSQL_USER=pancreatic_user`, `MYSQL_PASSWORD=pancreatic_password`, `MYSQL_DATABASE=pancreatic_ai_db` — set `$env:DB_USERNAME` and `$env:DB_PASSWORD` to match.)*

### Option C — Zero-Database Dev Mode (H2 In-Memory in MySQL Mode)
If MySQL is unavailable, skip MySQL setup and start Spring Boot in Step 3 with `--spring.profiles.active=dev`:
```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

---

## Step 2: Start the Python AI Inference Microservice (Port `8000`)

Open **Terminal 1** in PowerShell:

```powershell
cd e:\project\dd\pancreatic-cancer-fullstack\ai-service
$env:PYTHONPATH = "."
..\..\cancer_detection\.venv\Scripts\python.exe -m app.main
```

Wait until you see:
```text
Loaded model checkpoint: medical_grade_model.pth
Starting ThreadingHTTPServer AI service on http://0.0.0.0:8000
```

**Verify AI Service:** Open `http://localhost:8000/health` in your browser or run:
```powershell
Invoke-RestMethod http://localhost:8000/health
```
Expected: `status: "UP"`, `model_ready: true`, `model_type: "MedicalGradeHybridCNN"`.

> *(Optional)* If you want to use a fresh Python environment instead of `..\cancer_detection\.venv`, create a venv and run `pip install -r ai-service/requirements.txt`, and set `$env:PANCREATIC_MODELS_DIR` if the `.pth` models are stored elsewhere.

---

## Step 3: Start the Spring Boot Backend (Port `8080`)

Open **Terminal 2** in PowerShell:

```powershell
cd e:\project\dd\pancreatic-cancer-fullstack\backend
# Set MySQL credentials if not configured in application.yml:
# $env:DB_USERNAME = "root"
# $env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"

mvn spring-boot:run
```

Wait until you see:
```text
Started PancreaticCancerApplication in ... seconds
```

On startup, `DataInitializer` automatically seeds:
- **Doctor account:** `dr.sharma` / `Doctor@123`
- **Admin account:** `admin` / `Admin@123`
- **3 sample patients:** `PT-2026-001` (John Doe), `PT-2026-002` (Priya Nair), `PT-2026-003` (Rohan Verma)

**Verify Backend & Swagger UI:**
- Health Check: `http://localhost:8080/api/health` (confirms both `"backend": "UP"` and `"aiService.status": "UP"`)
- Swagger / OpenAPI Docs: `http://localhost:8080/swagger-ui.html`

---

## Step 4: Install & Start the React Frontend (Port `5173`)

Open **Terminal 3** in PowerShell:

```powershell
cd e:\project\dd\pancreatic-cancer-fullstack\frontend
npm install
npm run dev
```

*(You only need `npm install` the first time.)*

Wait until you see:
```text
VITE v6.x  ready in ... ms
➜  Local:   http://localhost:5173/
```

---

## Quick One-Command Startup (Windows)

Once `npm install` has been run in `frontend/` and MySQL credentials are configured, you can launch all three services at once from the project root:

```powershell
cd e:\project\dd\pancreatic-cancer-fullstack
.\start-all.ps1
```

---

## Step 5: End-to-End Usage Walkthrough

1. **Open the App:** Navigate to `http://localhost:5173` in your browser.
2. **Sign In:** Use the seeded credentials (`dr.sharma` / `Doctor@123`) or click **Register Account** to create a new clinician account.
3. **Dashboard (`/`):** Verify KPI cards, Normal vs Tumor breakdown, and **Python AI Microservice Status: ONLINE**.
4. **Manage Patients (`/patients`):** Search, add, edit, or delete patient records in MySQL.
5. **Analyze a CT Scan (`/analyze`):**
   - Select a patient.
   - Upload a real CT scan test image from:
     - Normal sample: `..\cancer_detection\Dataset\test\normal\1-001.jpg`
     - Tumor sample: `..\cancer_detection\Dataset\test\pancreatic_tumor\1-001.jpg`
   - Optionally enter clinical notes and click **Analyze CT Scan**.
   - View the prediction (`Normal Tissue` / `Pancreatic Tumor`), confidence level, probability bars, risk badge, and medical recommendations.
6. **Review & Export PDF (`/history` → `/reports/{id}`):**
   - Filter past scans by query, risk level, or review status.
   - Open a report to add radiologist notes and set review decision (`CONFIRMED` / `OVERRIDDEN`).
   - Click **Download Official PDF Report** to generate and download an A4 clinical PDF (`OpenPDF`).

---

## Running Automated Tests & Production Builds

### Backend JUnit 5 + MockMvc Integration Test
Runs against H2 in MySQL mode with a mocked `AiInferenceClient` (no external DB or Python server required):
```powershell
cd e:\project\dd\pancreatic-cancer-fullstack\backend
mvn test
```

### Frontend TypeScript Check & Production Build
```powershell
cd e:\project\dd\pancreatic-cancer-fullstack\frontend
npm run build
```

---

## Troubleshooting

| Issue | Cause | Fix |
|---|---|---|
| `Access denied for user 'root'@'localhost'` | MySQL password mismatch | Set `$env:DB_PASSWORD="YOUR_PASSWORD"` or update `backend/src/main/resources/application.yml` (or run with `dev` H2 profile) |
| `Python AI inference service is unavailable` | Port `8000` service not started | Run Terminal 1 (`python -m app.main`) and check `http://localhost:8000/health` |
| `ECONNREFUSED` on `/api/*` in Vite | Spring Boot (`:8080`) not ready yet | Wait for `Started PancreaticCancerApplication` in Terminal 2 and retry |
| Non-medical image rejected (`400 Bad Request`) | Uploaded image is colorful or `<128x128` px | Use grayscale abdominal CT images (e.g., from `..\cancer_detection\Dataset\test\`) or check *Bypass strict grayscale CT pre-validation* for testing |
| Port `8000`, `8080`, or `5173` already in use | Previous instance still running | Stop the old process or change ports in `AI_SERVICE_PORT`, `application.yml`, and `vite.config.ts` |

---

## Key REST Endpoints

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/auth/login` | Public | Authenticate and receive HS256 JWT token |
| `POST` | `/api/auth/register` | Public | Register a new clinician account |
| `GET` | `/api/auth/me` | JWT | Get authenticated user profile |
| `GET` | `/api/health` | Public | Backend + Python AI microservice health check |
| `GET` | `/api/dashboard/summary` | JWT | Clinical KPIs, risk counts, and AI model status |
| `GET/POST/PUT/DELETE` | `/api/patients` | JWT | Full Patient CRUD and search |
| `POST` | `/api/analyses/predict` | JWT | Upload CT scan, invoke Python Quantum-CNN API, persist result |
| `GET` | `/api/analyses` | JWT | Search/filter scan history (`q`, `riskLevel`, `reviewStatus`) |
| `PATCH` | `/api/analyses/{id}/review` | JWT | Radiologist clinical sign-off and notes |
| `GET` | `/api/analyses/{id}/image` | Public | Retrieve stored CT scan image |
| `GET` | `/api/analyses/{id}/report/pdf` | JWT | Generate & download clinical PDF report (OpenPDF) |
