# Complete 0-to-End Full Stack Java Learning Guide

> **How to use this document:** Every single technology, pattern, annotation, and concept used in `pancreatic-cancer-fullstack` is explained here **from scratch (`0` to `end`)**—what the concept is, why it exists, how it works under the hood, and exactly which file in this project implements it.

---

## Table of Contents
- [Module 1: Core Java 21 & Maven Build System](#module-1-core-java-21--maven-build-system)
- [Module 2: Spring Boot Core, Configuration & REST APIs](#module-2-spring-boot-core-configuration--rest-apis)
- [Module 3: MySQL 8.0, Spring Data JPA & Hibernate](#module-3-mysql-80-spring-data-jpa--hibernate)
- [Module 4: Spring Security & Stateless HS256 JWT Authentication](#module-4-spring-security--stateless-hs256-jwt-authentication)
- [Module 5: Microservice Communication & OpenPDF Report Generation](#module-5-microservice-communication--openpdf-report-generation)
- [Module 6: React 18, TypeScript & Vite Frontend](#module-6-react-18-typescript--vite-frontend)
- [Module 7: Python AI/ML, CT Image Validation & Quantum Deep Learning](#module-7-python-aiml-ct-image-validation--quantum-deep-learning)
- [Module 8: Automated Testing, Docker & Local Orchestration](#module-8-automated-testing-docker--local-orchestration)
- [5-Week Study Plan (0 to Interview-Ready)](#5-week-study-plan-0-to-interview-ready)

---

## Module 1: Core Java 21 & Maven Build System

### 1.1 Java `record` Types (Immutable DTOs)
- **What it is:** Introduced in Java 16 and standard in Java 21, a `record` is a compact class for immutable data carriers. The compiler automatically generates `private final` fields, a canonical constructor, getter-like accessors (`name()`, not `getName()`), `equals()`, `hashCode()`, and `toString()`.
- **Why we use it:** REST request/response objects (DTOs) should never mutate after creation and shouldn't expose internal JPA database entities directly.
- **In this project:** [AuthDtos.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/dto/AuthDtos.java), [PatientDtos.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/dto/PatientDtos.java), [AnalysisDtos.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/dto/AnalysisDtos.java) (`LoginRequest`, `PatientResponse`, `ScanAnalysisResponse`, `DashboardSummaryResponse`).

### 1.2 Java NIO File I/O (`java.nio.file`)
- **What it is:** Modern non-blocking/path-safe file API (`Path`, `Paths`, `Files`) replacing legacy `java.io.File`.
- **Why we use it:** When a clinician uploads a CT scan image, the backend must safely create upload directories, normalize paths to prevent path traversal, write image bytes to disk, read bytes back when serving `/api/analyses/{id}/image`, and delete orphaned files when a scan is deleted.
- **In this project:** `Files.createDirectories`, `Files.write`, `Files.readAllBytes`, `Files.deleteIfExists` in [ScanAnalysisService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/ScanAnalysisService.java) and [PdfReportService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/PdfReportService.java).

### 1.3 Java Streams & Functional Pipelines
- **What it is:** Declarative collection processing (`collection.stream().map(...).filter(...).toList()`) that avoids mutable loop boilerplate.
- **Why we use it:** Converting lists of JPA entities to DTO responses (`toResponse`) and computing dashboard aggregates (average confidence across scans).
- **In this project:** `DashboardService.java` (`all.stream().mapToDouble(...).average().orElse(0.0)`) and `PatientService.java` / `ScanAnalysisService.java`.

### 1.4 Standard JDK Cryptography (`javax.crypto.Mac` & `MessageDigest`)
- **What it is:** Built-in Java cryptographic APIs for keyed hashing (HMAC-SHA256) and constant-time byte comparison (`MessageDigest.isEqual`).
- **Why we use it:** To sign and verify JWT tokens cleanly without extra third-party JWT dependencies, while preventing timing side-channel attacks during signature checks.
- **In this project:** [JwtService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/security/JwtService.java).

### 1.5 Apache Maven (`pom.xml`)
- **What it is:** Java build automation and dependency management tool. `pom.xml` declares parent POM (`spring-boot-starter-parent:3.5.6`), JDK version (`21`), dependencies, scopes (`compile`, `runtime`, `test`), and build plugins.
- **Why we use it:** Resolves compatible versions of Spring Web, JPA, Security, MySQL driver, OpenPDF, and JUnit consistently via `mvn test` and `mvn spring-boot:run`.
- **In this project:** [pom.xml](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/pom.xml).

---

## Module 2: Spring Boot Core, Configuration & REST APIs

### 2.1 Inversion of Control (IoC) & Constructor Injection
- **What it is:** Spring creates and manages object lifecycles ("beans") inside its `ApplicationContext` (`@Service`, `@Repository`, `@RestController`, `@Component`, `@Configuration`) and injects dependencies automatically through constructors.
- **Why we use it:** Keeps components decoupled, makes dependencies explicit (`final` fields), and enables clean unit/integration testing with `@MockitoBean`.
- **In this project:** All controllers and services use constructor injection (no `@Autowired` field injection).

### 2.2 Externalized Configuration & Profiles (`YAML` + `@ConfigurationProperties`)
- **What it is:** Separating settings (DB URLs, passwords, ports, timeouts, secrets) from Java code using `application.yml`, environment variable placeholders `${VAR:default}`, and Spring Profiles (`dev` vs default `mysql`).
- **Why we use it:** Allows running against MySQL 8.0 in production/local (`application.yml`), H2 in-memory in dev (`application-dev.yml`), and isolated H2 in tests (`src/test/resources/application.yml`) without recompiling code.
- **In this project:** [application.yml](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/resources/application.yml), [application-dev.yml](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/resources/application-dev.yml), [AppProperties.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/config/AppProperties.java).

### 2.3 Startup Seeding (`CommandLineRunner`)
- **What it is:** A Spring Boot callback interface whose `run(String... args)` method executes once right after the application context initializes.
- **Why we use it:** Idempotently populates initial demo clinicians (`dr.sharma`, `admin`) and sample patients if the database is empty.
- **In this project:** [DataInitializer.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/config/DataInitializer.java).

### 2.4 REST Controllers, Multipart File Uploads & Binary Downloads
- **What it is:** Mapping HTTP verbs (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`) and URL paths to Java methods using `@RestController` and `@RequestMapping`.
  - `@RequestBody`: Deserializes JSON into a Java record.
  - `@RequestPart("file") MultipartFile`: Receives uploaded binary files from HTML `FormData`.
  - `ResponseEntity<byte[]>`: Streams raw bytes back with custom `Content-Type` (`image/png`, `application/pdf`) and `Content-Disposition: attachment`.
- **In this project:** [AuthController.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/controller/AuthController.java), [PatientController.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/controller/PatientController.java), [ScanAnalysisController.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/controller/ScanAnalysisController.java), [DashboardController.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/controller/DashboardController.java), [SystemHealthController.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/controller/SystemHealthController.java).

### 2.5 Jakarta Bean Validation & `@RestControllerAdvice` Global Exception Handling
- **What it is:**
  - **Bean Validation:** Declarative rules (`@NotBlank`, `@Email`, `@Min(0)`, `@Max(130)`, `@Size`) triggered by `@Valid` on controller inputs.
  - **`@RestControllerAdvice`:** A centralized interceptor that catches exceptions thrown anywhere in controllers/services and converts them into clean JSON error responses with proper HTTP status codes (`400`, `401`, `404`, `500`).
- **Why we use it:** Prevents duplicate `try/catch` blocks in every controller and ensures the React frontend always receives predictable `{ timestamp, status, error }` JSON.
- **In this project:** [GlobalExceptionHandler.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/exception/GlobalExceptionHandler.java), [ResourceNotFoundException.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/exception/ResourceNotFoundException.java), [BadRequestException.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/exception/BadRequestException.java).

### 2.6 OpenAPI 3 / Swagger UI (`springdoc-openapi`)
- **What it is:** Automatically inspects Spring controllers, DTOs, and validation annotations at runtime to generate interactive API documentation at `/swagger-ui.html`.
- **Why we use it:** Allows developers and interviewers to inspect and test every REST endpoint directly from a browser.

---

## Module 3: MySQL 8.0, Spring Data JPA & Hibernate

### 3.1 Relational Database Design (`MySQL 8.0`)
- **What it is:** Organizing clinical data into normalized tables with primary keys, unique constraints, foreign-key relationships, and B-Tree indexes for fast search/filtering.
- **Why we use it:** Guarantees referential integrity (every `scan_analyses` row belongs to a valid `patients` row; deleting a patient cascades to their scans, while deleting a user sets `analyzed_by_user_id` to `NULL` to preserve medical history).
- **In this project:** [schema.sql](file:///e:/project/dd/pancreatic-cancer-fullstack/database/schema.sql) (`users`, `patients`, `scan_analyses` + 4 indexes).

### 3.2 JPA Entities & ORM Mapping
- **What it is:** Object-Relational Mapping (ORM) maps Java classes (`@Entity`) to database tables (`@Table`), fields to columns (`@Column`), and relationships (`@ManyToOne`).
- **Key concepts used:**
  - `GenerationType.IDENTITY`: Uses MySQL `AUTO_INCREMENT`.
  - `FetchType.LAZY`: Prevents loading related `Patient`/`User` rows unless needed.
  - `@PrePersist` / `@PreUpdate`: Automatically stamps `createdAt` and `updatedAt`.
- **In this project:** [User.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/entity/User.java), [Patient.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/entity/Patient.java), [ScanAnalysis.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/entity/ScanAnalysis.java).

### 3.3 Spring Data JPA Repositories, JPQL & `JOIN FETCH`
- **What it is:** Extending `JpaRepository<Entity, ID>` generates CRUD SQL automatically. For custom search/aggregation, we write **derived queries** (`existsByPatientCode`) or **JPQL** (`@Query`).
- **Solving `LazyInitializationException` & N+1 Queries:** Because `spring.jpa.open-in-view` is `false` (best practice—closes DB sessions before JSON/PDF serialization), accessing a lazy `patient` association outside a transaction fails. Using `JOIN FETCH s.patient p LEFT JOIN FETCH s.analyzedBy` loads everything in **one SQL `JOIN` query**.
- **In this project:** [ScanAnalysisRepository.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/repository/ScanAnalysisRepository.java), [PatientRepository.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/repository/PatientRepository.java), [UserRepository.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/repository/UserRepository.java).

### 3.4 Transaction Management (`@Transactional`)
- **What it is:** Ensures all database operations inside a service method succeed or roll back atomically. `readOnly = true` optimizes read queries and keeps the Hibernate session open while rendering PDFs.
- **In this project:** [ScanAnalysisService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/ScanAnalysisService.java), [PdfReportService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/PdfReportService.java), [PatientService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/PatientService.java).

---

## Module 4: Spring Security & Stateless HS256 JWT Authentication

### 4.1 Password Hashing (`BCrypt`)
- **What it is:** Never store plaintext passwords. `BCryptPasswordEncoder` hashes passwords with a random per-user salt and configurable work factor so stolen DB rows cannot be reversed.
- **In this project:** Configured as a `@Bean` in [SecurityConfig.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/security/SecurityConfig.java), used in `DataInitializer` and `AuthService`.

### 4.2 Stateless JWT Authentication (RFC 7519 HS256)
- **What it is:** Instead of server-side HTTP sessions (`JSESSIONID`), on login the server issues a signed JSON Web Token (`header.payload.signature`). Every subsequent request carries `Authorization: Bearer <token>`.
- **How our `JwtService` works:**
  1. Encodes `{ "alg": "HS256", "typ": "JWT" }` and `{ "sub": username, "role": role, "iat": ..., "exp": ... }` in Base64URL.
  2. Signs `header.payload` using `HmacSHA256` and the server's secret key.
  3. On incoming requests, recomputes the signature, compares with `MessageDigest.isEqual`, and checks `exp`.
- **In this project:** [JwtService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/security/JwtService.java).

### 4.3 Security Filter Chain, `OncePerRequestFilter` & CORS
- **What it is:**
  - `JwtAuthenticationFilter` extends `OncePerRequestFilter` and runs before `UsernamePasswordAuthenticationFilter`. If a valid Bearer token is present, it loads `UserDetails` via `CustomUserDetailsService` and populates `SecurityContextHolder`.
  - `SecurityFilterChain` disables CSRF (safe for stateless Bearer JWT APIs), sets `SessionCreationPolicy.STATELESS`, permits public auth/health/Swagger/image endpoints, and locks down everything else.
  - `CorsConfigurationSource` tells browsers which frontend origins (`http://localhost:5173`) and HTTP methods are allowed.
- **In this project:** [JwtAuthenticationFilter.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/security/JwtAuthenticationFilter.java), [SecurityConfig.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/security/SecurityConfig.java), [CustomUserDetailsService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/security/CustomUserDetailsService.java).

---

## Module 5: Microservice Communication & OpenPDF Report Generation

### 5.1 Synchronous REST Integration with Spring `RestClient`
- **What it is:** Spring Framework 6.1+ fluent synchronous HTTP client (`RestClient`), replacing legacy `RestTemplate`.
- **Why we use it:** Spring Boot communicates with the Python AI microservice (`http://localhost:8000`) for `/health` and `/api/v1/predict-base64`.
- **Production subtlety solved:** `SimpleClientHttpRequestFactory` uses `Transfer-Encoding: chunked` unless `Content-Length` is provided. We serialize the JSON payload to `byte[]` with Jackson `ObjectMapper` and set `.contentLength(jsonBytes.length)` explicitly.
- **In this project:** [RestClientConfig.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/config/RestClientConfig.java), [AiInferenceClient.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/AiInferenceClient.java).

### 5.2 Programmatic PDF Generation (`OpenPDF`)
- **What it is:** Java library (`com.github.librepdf:openpdf`) for creating PDF documents (`Document`, `PdfWriter`, `Paragraph`, `PdfPTable`, `PdfPCell`, `Image`) directly into a `ByteArrayOutputStream`.
- **Why we use it:** Generates downloadable A4 clinical diagnostic reports containing patient details, color-coded AI prediction, probability breakdown, embedded CT scan thumbnail, recommendations, and doctor notes.
- **In this project:** [PdfReportService.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/main/java/com/medical/pancreatic/service/PdfReportService.java).

---

## Module 6: React 18, TypeScript & Vite Frontend

### 6.1 TypeScript Types & Generic API Client
- **What it is:** Static type checking on top of JavaScript (`interface`, union types, generics `request<T>`) catching API contract mismatches at build time (`tsc`).
- **How `client.ts` works:** A centralized wrapper around browser `fetch()` that automatically injects `Authorization: Bearer <token>`, skips `Content-Type: application/json` for `FormData` file uploads, parses backend validation errors, and triggers browser file downloads for PDF `Blob` responses (`URL.createObjectURL`).
- **In this project:** [types.ts](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/types.ts), [client.ts](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/api/client.ts).

### 6.2 Vite Bundler & Dev Server Proxy
- **What it is:** Fast ES-module dev server and Rollup production bundler (`npm run build`).
- **Why we use the proxy:** Forwarding `/api` from `http://localhost:5173` to `http://127.0.0.1:8080` lets the frontend call relative `/api/...` URLs seamlessly in development.
- **In this project:** [vite.config.ts](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/vite.config.ts).

### 6.3 React Context (`AuthContext`) & Protected Routing (`react-router-dom`)
- **What it is:**
  - `createContext` + `useContext`: Shares global authentication state (`user`, `login`, `register`, `logout`) across the entire component tree without prop-drilling.
  - `ProtectedRoute` + `<Outlet />`: Checks auth state before rendering child pages, redirecting unauthenticated visitors to `/login`.
- **In this project:** [AuthContext.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/context/AuthContext.tsx), [App.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/App.tsx), [Layout.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/components/Layout.tsx).

### 6.4 Clinical UI Pages & Hooks (`useState`, `useEffect`, `useParams`)
- **Dashboard ([DashboardPage.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/pages/DashboardPage.tsx)):** Fetches KPIs & live AI status via `useEffect`.
- **CT Analysis ([AnalyzeScanPage.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/pages/AnalyzeScanPage.tsx)):** Uses `URL.createObjectURL` for instant local image preview and `FormData` upload.
- **History & Filters ([HistoryPage.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/pages/HistoryPage.tsx)):** Multi-parameter query string filtering.
- **Patients CRUD ([PatientsPage.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/pages/PatientsPage.tsx)):** Modal-driven Create/Edit/Delete operations.
- **Report & Review ([ReportDetailPage.tsx](file:///e:/project/dd/pancreatic-cancer-fullstack/frontend/src/pages/ReportDetailPage.tsx)):** Reads route `:id` via `useParams` and persists radiologist decisions via `PATCH`.

---

## Module 7: Python AI/ML, CT Image Validation & Quantum Deep Learning

### 7.1 Computer Vision Pre-Validation (`ct_validator.py`)
- **What it is:** A deterministic image-processing gate that rejects non-medical photos, documents, blank images, or tiny thumbnails **before** running neural inference.
- **Techniques used:**
  - Resolution check (`>= 128×128`)
  - Luminance conversion & RGB channel divergence (`rg_diff`, `gb_diff`) to enforce grayscale CT scans
  - Contrast & brightness thresholds (`mean_intensity`, `std_intensity`)
  - Smoothed 256-bin histogram peak counting (`gaussian_filter1d`) to reject noisy graphics
  - Edge density (`Canny` / `Sobel` gradient magnitude) & circular anatomy check (`HoughCircles` / radial border-vs-center brightness)
  - Texture granularity (`Laplacian` variance)
- **In this project:** [ct_validator.py](file:///e:/project/dd/pancreatic-cancer-fullstack/ai-service/app/ct_validator.py).

### 7.2 Deep Learning with PyTorch (`MedicalGradeHybridCNN`)
- **What it is:** A hybrid neural network combining transfer learning with a custom classifier:
  1. **ResNet18 Backbone:** Extracts 512 spatial features from a `224×224` ImageNet-normalized CT image.
  2. **Medical Processor (`MLP`):** Compresses 512 → 256 → 128 → 64 → 32 features using `Linear`, `BatchNorm1d`, `ReLU`, `Dropout`, and `Tanh`.
  3. **Classifier Head:** Concatenates 32 classical features + 4 quantum features (`36` total) → 32 → 16 → 1 (`Sigmoid` probability).
- **Offline safety & key remapping:** Instantiates `models.resnet18(weights=None)` so startup never stalls downloading weights, and `_remap_state_dict` normalizes legacy layer names when loading `medical_grade_model.pth`.
- **In this project:** [model_service.py](file:///e:/project/dd/pancreatic-cancer-fullstack/ai-service/app/model_service.py).

### 7.3 Quantum Machine Learning (`PennyLane`)
- **What it is:** A **4-qubit, 3-layer variational quantum circuit** (`qml.device("default.qubit", wires=4)`) integrated directly into PyTorch via `qml.QNode(..., interface="torch")`:
  - **Angle Encoding:** Maps normalized classical features into qubit rotations (`RY`, `RZ`).
  - **Parameterized Ansatz:** 3 layers of trainable 3-parameter `Rot` gates + `CNOT` entanglement across adjacent qubits.
  - **Measurement:** Returns 4 `PauliZ` expectation values (`[-1, 1]`), concatenated back into the classical network.
- **In this project:** `MedicalQuantumCircuit` and `MedicalQuantumLayer` in [model_service.py](file:///e:/project/dd/pancreatic-cancer-fullstack/ai-service/app/model_service.py).

### 7.4 Stability, Calibration & Risk Stratification
- **What it is:**
  - Runs **3 forward passes** under `torch.no_grad()` + `threading.Lock()`, taking the outlier-trimmed average (`raw_probability`).
  - Applies piecewise linear **probability calibration** (`0.41–0.47 → 0.05–0.20` for Normal, `0.67–0.76 → 0.80–0.95` for Tumor) to produce clinically readable confidence percentages.
  - Computes `uncertainty`, `risk_level` (`LOW`, `MODERATE`, `HIGH`), `requires_review`, and tailored clinical recommendations.

### 7.5 Python REST Microservice Internals (`main.py`)
- **What it is:** Exposes JSON & multipart endpoints (`/health`, `/api/v1/model-info`, `/api/v1/validate*`, `/api/v1/predict*`). Uses FastAPI/Uvicorn if available and falls back cleanly to Python's standard library `ThreadingHTTPServer`, including explicit HTTP `Transfer-Encoding: chunked` body decoding.
- **In this project:** [main.py](file:///e:/project/dd/pancreatic-cancer-fullstack/ai-service/app/main.py).

---

## Module 8: Automated Testing, Docker & Local Orchestration

### 8.1 Full Backend Integration Testing (`MockMvc` + `@MockitoBean`)
- **What it is:** `@SpringBootTest` + `@AutoConfigureMockMvc` boots the full Spring Security filter chain, controllers, services, JPA repositories, and OpenPDF against an in-memory H2 database (`MODE=MySQL`), while `@MockitoBean AiInferenceClient` isolates the test from external Python/network dependencies.
- **In this project:** [PancreaticCancerApplicationTests.java](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/test/java/com/medical/pancreatic/PancreaticCancerApplicationTests.java) and [src/test/resources/application.yml](file:///e:/project/dd/pancreatic-cancer-fullstack/backend/src/test/resources/application.yml).

### 8.2 Containerization & PowerShell Automation
- **Docker Compose:** Defines a reproducible `mysql:8.0` service with named persistent volume, healthcheck, and automatic schema initialization → [docker-compose.yml](file:///e:/project/dd/pancreatic-cancer-fullstack/docker-compose.yml).
- **PowerShell Launcher:** Automates starting Python (`:8000`), Spring Boot (`:8080`), and React Vite (`:5173`) → [start-all.ps1](file:///e:/project/dd/pancreatic-cancer-fullstack/start-all.ps1).

---

## 5-Week Study Plan (0 to Interview-Ready)

| Week | Focus Area | Concrete Goal Using This Repo |
|---|---|---|
| **Week 1** | Core Java 21 + SQL | Master `record`, Streams, `Files`, and trace [schema.sql](file:///e:/project/dd/pancreatic-cancer-fullstack/database/schema.sql) |
| **Week 2** | Spring Boot + JPA/Hibernate | Trace `PatientController` → `PatientService` → `PatientRepository`, understand `JOIN FETCH` |
| **Week 3** | Spring Security + JWT + Testing | Trace `AuthController` → `JwtService` → `JwtAuthenticationFilter` and run `mvn test` |
| **Week 4** | React + TypeScript + Vite | Trace `AuthContext`, `client.ts`, `AnalyzeScanPage.tsx`, and `npm run build` |
| **Week 5** | Python AI Microservice + System Design | Study `ct_validator.py`, `model_service.py`, and practice explaining the 0-to-end flow using [INTERVIEW_AND_ARCHITECTURE_GUIDE.md](./INTERVIEW_AND_ARCHITECTURE_GUIDE.md) |

