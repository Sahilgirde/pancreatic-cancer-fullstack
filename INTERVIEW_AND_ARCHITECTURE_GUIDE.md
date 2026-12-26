# Pancreatic Cancer AI Detection System — Complete 0-to-End Blueprint & Java Full Stack Interview Guide

> **Purpose of this document:** A single, self-contained reference covering the entire technology stack, system architecture diagrams, end-to-end flowcharts, database schema, **every single file and its contents**, real debugging lessons, and a complete script to explain this project from scratch (`0` to `end`) to a Full Stack Java Developer interviewer.

---

## 1. Elevator Pitch (30-Second Interview Summary)

> *"I re-engineered a standalone Python/Tkinter pancreatic cancer desktop prototype into a production-structured **3-tier Full Stack Java web application**. The frontend is a **React 18 + TypeScript + Vite** clinical portal; the core backend is a **Java 21 + Spring Boot 3.5** REST API secured with stateless **HS256 JWT authentication**, backed by **MySQL 8.0** via **Spring Data JPA/Hibernate**, with **OpenPDF** report export and **Swagger/OpenAPI** documentation. Because the trained deep-learning model uses **PyTorch (ResNet18) + PennyLane (4-qubit Quantum Layer)**, I isolated ML inference into a dedicated **Python REST microservice** that Spring Boot orchestrates over HTTP."*

### Why Upgrade From Tkinter Desktop to Full Stack Java?
| Limitation in Original `cancer_detection` (Tkinter) | Solution in `pancreatic-cancer-fullstack` |
|---|---|
| Single-user local desktop UI only | Multi-user web SPA (**React + Vite**) accessible from any browser |
| No authentication or clinician attribution | **Spring Security + HS256 JWT** (`DOCTOR` / `ADMIN` roles) |
| Local `analysis_logs.db` (SQLite) | Relational **MySQL 8.0** (`users`, `patients`, `scan_analyses`) with foreign keys & indexes |
| Tight coupling between GUI and PyTorch | **Microservice boundary**: Java Spring Boot owns business logic, auth, persistence, & PDF; Python owns ML/DL inference |
| No clinical review workflow | Radiologist sign-off (`PENDING_REVIEW`, `AUTO_CLEARED`, `CONFIRMED`, `OVERRIDDEN`) + notes |

---

## 2. Complete Tech Stack

| Tier | Technology & Version | Role in System |
|---|---|---|
| **Frontend** | React `18.3.1`, TypeScript `5.7.3`, Vite `6.x` | Single-Page Application (SPA), state management, dev proxy (`/api` → `127.0.0.1:8080`) |
| **Routing & Icons** | `react-router-dom` `7.1.5`, `lucide-react` `0.475.0` | Client-side protected routes, clinical UI icons |
| **Backend Core** | Java `21` (LTS), Spring Boot `3.5.6`, Maven `3.9.9` | REST API controllers, layered services, configuration, dependency injection |
| **Security** | Spring Security + custom RFC 7519 HS256 `JwtService`, `BCryptPasswordEncoder` | Stateless Bearer token auth, password hashing, CORS policy |
| **Persistence** | Spring Data JPA / Hibernate `6.6.29`, MySQL Connector/J, H2 (`dev`/`test`) | ORM entities, JPQL `JOIN FETCH` search queries, transactional integrity |
| **PDF & Docs** | LibrePDF OpenPDF `2.0.3`, `springdoc-openapi-starter-webmvc-ui` `2.8.13` | Clinical PDF report generation with embedded CT image, Swagger UI (`/swagger-ui.html`) |
| **Database** | MySQL `8.0` (`pancreatic_ai_db`) | Persistent storage for users, patients, and scan analyses |
| **AI Microservice** | Python `3.12`, FastAPI (optional) + `ThreadingHTTPServer` fallback | REST API wrapping CT validation and ML inference |
| **ML / Quantum DL** | PyTorch `2.10.0`, TorchVision `0.25.0`, PennyLane `0.44.0`, Pillow, NumPy, SciPy | `MedicalGradeHybridCNN` (`ResNet18` + 4-qubit 3-layer variational quantum circuit) |
| **Testing** | JUnit 5, Spring Boot Test (`MockMvc`, `@MockitoBean`), H2 MySQL-mode | End-to-end controller + security + JPA + PDF integration test |

---

## 3. System Blueprint & Architecture Diagrams

### 3.1 High-Level 3-Tier Microservice Architecture

```mermaid
flowchart LR
    User["Clinician / Radiologist Browser"] -->|"HTTP :5173 (React SPA)"| Vite["Vite Dev Server & /api Proxy"]
    Vite -->|"REST + Bearer JWT (:8080)"| SB["Spring Boot 3.5 REST API (Java 21)"]
    
    subgraph JavaBackend["Spring Boot Backend (:8080)"]
        Sec["SecurityConfig + JwtAuthenticationFilter"]
        Ctrl["REST Controllers (Auth, Patient, ScanAnalysis, Dashboard)"]
        Svc["Services (ScanAnalysisService, PdfReportService, AiInferenceClient)"]
        Repo["Spring Data JPA Repositories"]
        Sec --> Ctrl --> Svc --> Repo
    end

    Repo -->|"JDBC (:3306)"| MySQL[("MySQL 8.0: pancreatic_ai_db")]
    Svc -->|"Local Disk"| Disk[("uploads/scans/")]
    Svc -->|"HTTP JSON Base64 (:8000)"| PyAI["Python AI Inference Microservice"]

    subgraph AIService["Python AI Microservice (:8000)"]
        HTTP["main.py (FastAPI / ThreadingHTTPServer)"]
        Val["ct_validator.py (CT Pre-check)"]
        Model["model_service.py (MedicalGradeHybridCNN)"]
        PTH[("medical_grade_model.pth (43.4 MB)")]
        HTTP --> Val --> Model --> PTH
    end
```

### 3.2 End-to-End CT Scan Analysis & PDF Flowchart (0 to End)

```mermaid
flowchart TD
    A["1. Doctor logs in on React LoginPage"] -->|"POST /api/auth/login"| B["2. Spring Security verifies BCrypt password & issues HS256 JWT"]
    B --> C["3. Doctor opens AnalyzeScanPage, picks Patient & CT Image"]
    C -->|"POST /api/analyses/predict (multipart/form-data + JWT)"| D["4. JwtAuthenticationFilter validates token & sets SecurityContext"]
    D --> E["5. ScanAnalysisController delegates to ScanAnalysisService"]
    E --> F["6. AiInferenceClient encodes image bytes to Base64 & POSTs to Python :8000"]
    F --> G{"7. ct_validator.py: Is valid grayscale CT?"}
    G -->|"No"| H["Return error=True -> Spring throws 400 BadRequestException -> UI alert"]
    G -->|"Yes"| I["8. MedicalGradeHybridCNN runs 3 forward passes (ResNet18 + PennyLane)"]
    I --> J["9. Outlier-trimmed average -> Calibrate probability -> Risk & Recommendations"]
    J -->|"JSON response"| K["10. ScanAnalysisService saves image to uploads/scans & inserts row in MySQL"]
    K -->|"201 Created (ScanAnalysisResponse)"| L["11. React renders probabilities, risk badge, and recommendations"]
    L --> M["12. Doctor downloads PDF (/report/pdf) or submits Clinical Review (PATCH /review)"]
```

### 3.3 Authentication & Authorization Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Doctor
    participant React as React AuthContext
    participant Filter as JwtAuthenticationFilter
    participant AuthCtrl as AuthController
    participant AuthSvc as AuthService
    participant DB as MySQL (users)

    Doctor->>React: Enter credentials (dr.sharma / Doctor@123)
    React->>AuthCtrl: POST /api/auth/login
    AuthCtrl->>AuthSvc: login(LoginRequest)
    AuthSvc->>DB: Load User by username
    AuthSvc->>AuthSvc: BCrypt verify + JwtService.generateToken()
    AuthCtrl-->>React: 200 OK { token, user }
    React->>React: Store JWT in localStorage

    Note over React,DB: Subsequent Protected API Call
    React->>Filter: GET /api/patients (Authorization: Bearer <JWT>)
    Filter->>Filter: Verify HS256 HMAC signature & exp timestamp
    Filter->>DB: CustomUserDetailsService.loadUserByUsername()
    Filter->>Filter: Populate SecurityContextHolder
    Filter-->>React: Request proceeds to PatientController -> 200 OK
```

### 3.4 MySQL Database ER Diagram

```mermaid
erDiagram
    USERS ||--o{ SCAN_ANALYSES : "analyzed_by (SET NULL)"
    PATIENTS ||--o{ SCAN_ANALYSES : "has_scans (CASCADE DELETE)"

    USERS {
        bigint id PK
        varchar username UK
        varchar email UK
        varchar password_hash
        varchar full_name
        varchar role
        varchar specialization
        timestamp created_at
    }

    PATIENTS {
        bigint id PK
        varchar patient_code UK
        varchar full_name
        int age
        varchar gender
        varchar phone
        varchar email
        text medical_history
        timestamp created_at
        timestamp updated_at
    }

    SCAN_ANALYSES {
        bigint id PK
        bigint patient_id FK
        bigint analyzed_by_user_id FK
        varchar original_filename
        varchar stored_image_path
        varchar prediction
        double confidence
        varchar confidence_level
        double normal_probability
        double tumor_probability
        double uncertainty
        double raw_probability
        varchar risk_level
        boolean requires_review
        varchar review_status
        text doctor_notes
        text recommendations
        varchar model_type
        boolean demo_mode
        timestamp analyzed_at
    }
```

### 3.5 Hybrid Quantum-Classical ML Pipeline (`MedicalGradeHybridCNN`)

```mermaid
flowchart LR
    Img["Input Image (RGB)"] --> Norm["Resize 224x224 + ImageNet Normalize"]
    Norm --> Res["ResNet18 Backbone (fc=Identity) -> 512 features"]
    Res --> Proc["medical_processor (Linear 512->256->128->64->32 + BatchNorm + ReLU + Dropout + Tanh)"]
    Proc -->|"32 features"| Q["MedicalQuantumLayer (4 qubits, 3 Rot+CNOT layers via PennyLane)"]
    Proc -->|"32 features"| Concat["Concatenate (32 + 4 = 36 features)"]
    Q -->|"4 PauliZ expectations"| Concat
    Concat --> Clf["medical_classifier (Linear 36->32->16->1 + Sigmoid)"]
    Clf --> Cal["3-Pass Median/Trimmed Mean -> Piecewise Linear Calibration -> Diagnosis"]
```

---

## 4. Complete File-by-File Inventory & Content Guide

Below is **every source file** in `e:\project\dd\pancreatic-cancer-fullstack` and exactly what it contains and why it exists.

### 4.1 Root & Database Files

| File | Contents & Responsibility |
|---|---|
| [README.md](file:///e:/project/dd/pancreatic-cancer-fullstack/README.md) | Setup guide, architecture overview, prerequisites, startup commands, demo credentials, and REST endpoint table. |
| [docker-compose.yml](file:///e:/project/dd/pancreatic-cancer-fullstack/docker-compose.yml) | Optional Docker setup for MySQL 8.0 (`pancreatic-ai-mysql` on port `3306`) auto-mounting `database/schema.sql`. |
| [start-all.ps1](file:///e:/project/dd/pancreatic-cancer-fullstack/start-all.ps1) | Windows PowerShell launcher starting Python AI (`8000`), Spring Boot (`8080`), and Vite (`5173`) in separate windows. |
| [database/schema.sql](file:///e:/project/dd/pancreatic-cancer-fullstack/database/schema.sql) | MySQL 8.0 DDL creating `pancreatic_ai_db` and tables `users`, `patients`, `scan_analyses` plus performance indexes (`idx_scan_patient`, `idx_scan_prediction`, `idx_scan_risk_level`, `idx_scan_analyzed_at`). |

---

### 4.2 Python AI Inference Microservice (`ai-service/`)

| File | Contents & Responsibility |
|---|---|
| [requirements.txt](file:///e:/project/dd/pancreatic-cancer-fullstack/ai-service/requirements.txt) | Python dependencies (`fastapi`, `uvicorn`, `torch`, `torchvision`, `pillow`, `numpy`, `scipy`, `opencv-python`, `pennylane`). |
| [app/__init__.py](file:///e:/project/dd/pancreatic-cancer-fullstack/ai-service/app/__init__.py) | Package marker initializing `app` as a Python package. |
| [app/ct_validator.py](file:///e:/project/dd/pancreatic-cancer-fullstack/ai-service/app/ct_validator.py) | `validate_ct_scan(image)`: Checks minimum `128x128` size, grayscale channel consistency, intensity mean/std, smoothed histogram peak noise (`<= 40`), edge density, circular body anatomy (`HoughCircles` or radial fallback), and Laplacian texture variance. Supports OpenCV when available and SciPy/NumPy fallback when absent. |
| [app/model_service.py](file:///e:/project/dd/pancreatic-cancer-fullstack/ai-service/app/model_service.py) | Defines `MedicalQuantumCircuit`, `MedicalQuantumLayer`, `MedicalGradeHybridCNN` (11,353,893 params), `SimpleCNN` fallback, `_remap_state_dict` (fixes legacy checkpoint key names), and thread-safe `PancreaticInferenceService`. Loads `medical_grade_model.pth` from `../cancer_detection/models/` with `weights=None` (offline safe), runs 3 forward passes, calibrates probabilities (`0.41-0.47 → 0.05-0.20` for Normal, `0.67-0.76 → 0.80-0.95` for Tumor), assigns `confidence_level`, `risk_level`, `requires_review`, and clinical `recommendations`. |
| [app/main.py](file:///e:/project/dd/pancreatic-cancer-fullstack/ai-service/app/main.py) | REST API server exposing `GET /health`, `GET /api/v1/model-info`, `POST /api/v1/validate`, `POST /api/v1/validate-base64`, `POST /api/v1/predict`, `POST /api/v1/predict-base64`. Runs FastAPI/Uvicorn if installed, or `StdlibAIRequestHandler` (`ThreadingHTTPServer`) with `_read_body()` supporting both `Content-Length` and HTTP `Transfer-Encoding: chunked`. |

---

### 4.3 Java Spring Boot Backend (`backend/`)

#### Build & Configuration
| File | Contents & Responsibility |
|---|---|
| [pom.xml](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/pom.xml) | Maven project descriptor (`spring-boot-starter-parent:3.5.6`, Java `21`, `web`, `data-jpa`, `security`, `validation`, `mysql-connector-j`, `h2`, `openpdf:2.0.3`, `springdoc-openapi-starter-webmvc-ui:2.8.13`, `spring-boot-starter-test`, `spring-security-test`). |
| [application.yml](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/resources/application.yml) | Main runtime configuration: port `8080`, multipart upload limits (`20MB`/`25MB`), MySQL datasource (`pancreatic_ai_db`), JPA `ddl-auto: update`, `open-in-view: false`, AI service base URL (`http://localhost:8000`), upload directory (`./uploads/scans`), JWT secret & 24h expiration, CORS origins, Swagger UI path. |
| [application-dev.yml](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/resources/application-dev.yml) | Optional zero-DB `dev` profile using H2 in `MODE=MySQL` with `/h2-console` enabled. |
| [PancreaticCancerApplication.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/PancreaticCancerApplication.java) | `@SpringBootApplication` entry point bootstrapping Spring context and embedded Tomcat (`:8080`). |

#### Config Package (`config/`)
| File | Contents & Responsibility |
|---|---|
| [AppProperties.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/config/AppProperties.java) | `@ConfigurationProperties(prefix = "app")` type-safe binding for `aiService`, `storage`, `jwt`, and `cors`. |
| [RestClientConfig.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/config/RestClientConfig.java) | Creates `RestClient` bean configured with base URL and connect/read timeouts for communicating with Python `:8000`. |
| [DataInitializer.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/config/DataInitializer.java) | `CommandLineRunner` that idempotently seeds `dr.sharma` (`DOCTOR`), `admin` (`ADMIN`) with BCrypt-hashed passwords, and 3 sample patients (`PT-2026-001`..`003`) if missing. |

#### Entities & Repositories (`entity/`, `repository/`)
| File | Contents & Responsibility |
|---|---|
| [User.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/entity/User.java) | JPA entity mapped to `users` (`id`, `username`, `email`, `passwordHash`, `fullName`, `role`, `specialization`, `createdAt`). |
| [Patient.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/entity/Patient.java) | JPA entity mapped to `patients` (`id`, `patientCode`, `fullName`, `age`, `gender`, `phone`, `email`, `medicalHistory`, `createdAt`, `updatedAt`). |
| [ScanAnalysis.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/entity/ScanAnalysis.java) | JPA entity mapped to `scan_analyses` with `@ManyToOne(LAZY)` to `Patient` and `User`, storing prediction, probabilities, uncertainty, risk, review status, notes, JSON recommendations, and file path. |
| [UserRepository.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/repository/UserRepository.java) | `findByUsername`, `findByEmail`, `existsByUsername`, `existsByEmail`. |
| [PatientRepository.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/repository/PatientRepository.java) | `findByPatientCode`, `existsByPatientCode`, `searchPatients` (JPQL case-insensitive search on name, code, email), `findAllByOrderByCreatedAtDesc`. |
| [ScanAnalysisRepository.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/repository/ScanAnalysisRepository.java) | `findByIdWithDetails` & `findAllWithDetailsOrderByAnalyzedAtDesc` (`JOIN FETCH` avoiding N+1 and lazy-init errors), `searchAnalyses` (multi-criteria filter by query, risk, review status), `findByPatientIdOrderByAnalyzedAtDesc`, and dashboard count queries. |

#### DTOs & Exceptions (`dto/`, `exception/`)
| File | Contents & Responsibility |
|---|---|
| [AuthDtos.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/dto/AuthDtos.java) | Java `record` types (`LoginRequest`, `RegisterRequest`, `UserInfo`, `AuthResponse`) with Jakarta validation annotations. |
| [PatientDtos.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/dto/PatientDtos.java) | `PatientRequest` (validated age `0..130`, email, non-blank name/gender) and `PatientResponse`. |
| [AnalysisDtos.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/dto/AnalysisDtos.java) | `AiPredictionResponse` (maps Python JSON), `ScanAnalysisResponse`, `ReviewUpdateRequest`, `DashboardSummaryResponse`. |
| [ResourceNotFoundException.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/exception/ResourceNotFoundException.java) | Runtime exception mapped to HTTP `404`. |
| [BadRequestException.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/exception/BadRequestException.java) | Runtime exception mapped to HTTP `400`. |
| [GlobalExceptionHandler.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/exception/GlobalExceptionHandler.java) | `@RestControllerAdvice` returning consistent JSON error payloads for `404`, `400`, `401 BadCredentials`, `MethodArgumentNotValidException` field errors, and `500`. |

#### Security (`security/`)
| File | Contents & Responsibility |
|---|---|
| [JwtService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/security/JwtService.java) | Generates and validates RFC 7519 HS256 JWT tokens using standard JDK `javax.crypto.Mac` (`HmacSHA256`), `MessageDigest.isEqual` (constant-time signature comparison), and Jackson `ObjectMapper`. |
| [CustomUserDetailsService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/security/CustomUserDetailsService.java) | Adapts `User` entity from MySQL into Spring Security `UserDetails` with `ROLE_<role>` authority. |
| [JwtAuthenticationFilter.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/security/JwtAuthenticationFilter.java) | `OncePerRequestFilter` extracting `Authorization: Bearer <token>`, validating it, and setting `UsernamePasswordAuthenticationToken` into `SecurityContextHolder`. |
| [SecurityConfig.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/security/SecurityConfig.java) | Configures stateless session management, CORS, `BCryptPasswordEncoder`, `AuthenticationManager`, permits `/api/auth/**`, `/api/health`, `/swagger-ui/**`, `/v3/api-docs/**`, and `GET /api/analyses/*/image`, and secures all other `/api/**` endpoints. |

#### Services & Controllers (`service/`, `controller/`)
| File | Contents & Responsibility |
|---|---|
| [AuthService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/AuthService.java) | Handles `login`, `register` (checks duplicate username/email, encodes password), and `getCurrentUser`. |
| [PatientService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/PatientService.java) | Full Patient CRUD (`listPatients`, `getPatient`, `createPatient` with auto-generated `PT-YYYY-XXXXXX` code, `updatePatient`, `deletePatient`). |
| [AiInferenceClient.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/AiInferenceClient.java) | `checkHealth()` (`GET /health`) and `predict()` (`POST /api/v1/predict-base64` with explicit `Content-Length` JSON bytes). |
| [ScanAnalysisService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/ScanAnalysisService.java) | Orchestrates scan analysis: validates patient & file, calls `AiInferenceClient`, stores image to `uploads/scans`, persists `ScanAnalysis` in MySQL, handles search/filter, review updates, deletion, and image byte loading. |
| [PdfReportService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/PdfReportService.java) | `@Transactional(readOnly = true)` OpenPDF builder generating A4 diagnostic reports with patient metadata, color-coded prediction, probability table, embedded CT image thumbnail, recommendations, and physician notes. |
| [DashboardService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/DashboardService.java) | Aggregates KPIs (total scans, patients, tumor/normal counts, pending review, high risk, avg confidence), AI health status, and 6 most recent analyses. |
| [AuthController.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/controller/AuthController.java) | `/api/auth/login`, `/api/auth/register`, `/api/auth/me`. |
| [SystemHealthController.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/controller/SystemHealthController.java) | `GET /api/health` returning backend status + Python AI microservice status. |
| [DashboardController.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/controller/DashboardController.java) | `GET /api/dashboard/summary`. |
| [PatientController.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/controller/PatientController.java) | `GET /api/patients`, `GET /api/patients/{id}`, `POST`, `PUT`, `DELETE`. |
| [ScanAnalysisController.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/controller/ScanAnalysisController.java) | `POST /api/analyses/predict`, `GET /api/analyses`, `GET /api/analyses/patient/{patientId}`, `GET /api/analyses/{id}`, `PATCH /api/analyses/{id}/review`, `DELETE /api/analyses/{id}`, `GET /api/analyses/{id}/image`, `GET /api/analyses/{id}/report/pdf`. |

#### Tests (`src/test/`)
| File | Contents & Responsibility |
|---|---|
| [test/resources/application.yml](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/test/resources/application.yml) | H2 MySQL-mode test database and isolated `./target/test-uploads` folder. |
| [PancreaticCancerApplicationTests.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/test/java/com/medical/pancreatic/PancreaticCancerApplicationTests.java) | Full `MockMvc` integration test exercising login, patient creation, multipart CT upload + `@MockitoBean` AI prediction, review update, PDF generation, and dashboard summary. |

---

### 4.4 React + TypeScript Frontend (`frontend/`)

| File | Contents & Responsibility |
|---|---|
| [package.json](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/package.json) | Dependencies (`react`, `react-dom`, `react-router-dom`, `lucide-react`) & scripts (`dev`, `build`, `preview`). |
| [vite.config.ts](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/vite.config.ts) | `host: true`, port `5173`, proxies `/api` requests to `http://127.0.0.1:8080`. |
| [tsconfig.json](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/tsconfig.json) | Strict TypeScript configuration for `ES2020` + `react-jsx`. |
| [index.html](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/index.html) | Root HTML shell mounting React into `#root`. |
| [src/main.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/main.tsx) | React root entry point importing `App.tsx` and `index.css`. |
| [src/index.css](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/index.css) | Clinical design system variables, responsive sidebar shell, cards, badges, tables, progress bars, and form controls. |
| [src/types.ts](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/types.ts) | TypeScript interfaces (`UserInfo`, `AuthResponse`, `Patient`, `ScanAnalysis`, `DashboardSummary`). |
| [src/api/client.ts](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/api/client.ts) | Centralized `fetch` wrapper attaching JWT `Bearer` token, parsing backend validation errors, and downloading PDF blobs. |
| [src/context/AuthContext.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/context/AuthContext.tsx) | Manages `user`, `loading`, `login()`, `register()`, `logout()`, and session rehydration via `/api/auth/me`. |
| [src/components/Layout.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/components/Layout.tsx) | Persistent dark clinical sidebar navigation + top header + `<Outlet />`. |
| [src/App.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/App.tsx) | `BrowserRouter` routes with `ProtectedRoute` guard redirecting unauthenticated users to `/login`. |
| [src/pages/LoginPage.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/pages/LoginPage.tsx) | Login & Doctor registration toggle with seeded demo credentials hint. |
| [src/pages/DashboardPage.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/pages/DashboardPage.tsx) | Displays KPI cards, live Python AI engine telemetry, Normal vs Tumor distribution bars, and recent analyses table. |
| [src/pages/AnalyzeScanPage.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/pages/AnalyzeScanPage.tsx) | Patient selector, CT scan drag/file upload with instant preview, optional notes & validation bypass checkbox, live diagnostic output & PDF download. |
| [src/pages/HistoryPage.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/pages/HistoryPage.tsx) | Multi-filter history table (search query, risk level, review status) with View, PDF Download, and Delete actions. |
| [src/pages/PatientsPage.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/pages/PatientsPage.tsx) | Patient search directory + modal form for Creating/Editing patients + Delete confirmation. |
| [src/pages/ReportDetailPage.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/pages/ReportDetailPage.tsx) | Full clinical report view with CT image preview, probability metrics, recommendations, radiologist review sign-off form (`PATCH /review`), and PDF export. |

---

## 5. Deep-Dive Engineering Decisions & Real Bugs Solved (Great for Interviews!)

1. **Why a Python Sidecar Microservice instead of running PyTorch inside Java?**
   - Our model (`MedicalGradeHybridCNN`) combines a **ResNet18 CNN** with a **PennyLane 4-qubit variational quantum layer** (`medical_grade_model.pth`). Quantum circuit execution (`qml.QNode`) is Python-native; exporting only to ONNX would drop or approximate the trained quantum parameters.
   - Keeping Python as a stateless HTTP inference service lets Spring Boot focus on enterprise concerns (auth, ACID transactions in MySQL, PDF reports, RBAC) while preserving **100% identical model predictions** (`Normal Tissue 84.71%` on `1-001.jpg`, `Pancreatic Tumor 86.21%` on `pancreatic_tumor/1-001.jpg`).

2. **Real Bug #1 Solved — HTTP `Transfer-Encoding: chunked` Mismatch:**
   - **Symptom:** End-to-end upload failed with `HTTP 400: Invalid image payload: cannot identify image file`.
   - **Root Cause:** Spring `RestClient` (`SimpleClientHttpRequestFactory`) sent JSON with `Transfer-Encoding: chunked` and no `Content-Length` header, so the Python server read `0` bytes.
   - **Fix:** Added explicit `Content-Length` serialization via `ObjectMapper` in `AiInferenceClient.java` **and** implemented full HTTP chunked-encoding decoding in `ai-service/app/main.py`.

3. **Real Bug #2 Solved — Hibernate `LazyInitializationException` with `open-in-view: false`:**
   - **Symptom:** `GET /api/analyses/{id}/report/pdf` returned `500: could not initialize proxy [Patient#3] - no session` under real Tomcat execution (even though `MockMvc` tests initially masked it).
   - **Root Cause:** `spring.jpa.open-in-view: false` closes the Hibernate `Session` right after the repository/service transaction returns, and `ScanAnalysis.patient` is `FetchType.LAZY`.
   - **Fix:** Added JPQL `JOIN FETCH` (`findByIdWithDetails`) in `ScanAnalysisRepository` and `@Transactional(readOnly = true)` on `PdfReportService.generateAnalysisReportPdf`.

4. **Real Bug #3 Solved — Windows IPv4/IPv6 `localhost` Proxy Resolution:**
   - **Symptom:** Vite returned `ConnectionRefusedError` / `AggregateError` on `127.0.0.1:5173`.
   - **Fix:** Enabled `host: true` and targeted `http://127.0.0.1:8080` explicitly in `vite.config.ts`.

---

## 6. Top Interview Questions & Crisp Answers

1. **Q: Walk me through what happens when a doctor clicks "Analyze CT Scan".**
   - React builds a `FormData` payload (`patientId`, `file`, `doctorNotes`) and sends `POST /api/analyses/predict` with `Authorization: Bearer <JWT>` through Vite's `/api` proxy to Spring Boot `:8080`.
   - `JwtAuthenticationFilter` validates the HS256 signature and expiration, loads `UserDetails`, and sets `SecurityContextHolder`.
   - `ScanAnalysisController` passes the request to `ScanAnalysisService`, which verifies the `Patient` exists in MySQL, sends the image Base64-encoded via `AiInferenceClient` to Python `:8000/api/v1/predict-base64`.
   - Python validates the image (`ct_validator.py`) and runs 3 forward passes through `MedicalGradeHybridCNN`, calibrates the probability, and returns JSON.
   - Spring saves the CT file to disk, persists `ScanAnalysis` in MySQL inside `@Transactional`, and returns `201 Created` (`ScanAnalysisResponse`) to React.

2. **Q: How did you implement JWT authentication in Spring Security?**
   - Stateless session policy (`SessionCreationPolicy.STATELESS`), CSRF disabled for REST API, `BCryptPasswordEncoder` for passwords, and a custom `OncePerRequestFilter` (`JwtAuthenticationFilter`) that validates an RFC 7519 HS256 token signed with `HmacSHA256` using constant-time `MessageDigest.isEqual`.

3. **Q: How do you avoid N+1 queries and LazyInitializationException in JPA?**
   - Set `spring.jpa.open-in-view: false` (best practice so DB connections aren't held during HTTP/JSON/PDF rendering), keep `@ManyToOne(fetch = FetchType.LAZY)` on entities, and explicitly fetch associations with JPQL `JOIN FETCH` queries (`findByIdWithDetails`, `findAllWithDetailsOrderByAnalyzedAtDesc`, `searchAnalyses`).

4. **Q: Why did you choose `3` forward passes and probability calibration in the AI service?**
   - Multiple passes with outlier trimming stabilize inference, and piecewise linear calibration maps compressed sigmoid outputs (`0.41–0.47` normal, `0.67–0.76` tumor) to clinically interpretable confidence ranges (`5–20%` and `80–95%`), flagging uncertain/low-confidence cases with `requiresReview = true` for mandatory radiologist sign-off.

5. **Q: How did you test the backend when Python AI or MySQL might not be running in CI?**
   - `src/test/resources/application.yml` configures H2 in `MODE=MySQL` so JPA/SQL behavior is verified with zero external DB setup, and `PancreaticCancerApplicationTests` uses `@MockitoBean AiInferenceClient` with `MockMvc` to test the full HTTP + Security + JPA + OpenPDF pipeline. In addition, we verified the real MySQL + Python AI + Vite stack end-to-end with live HTTP requests.

