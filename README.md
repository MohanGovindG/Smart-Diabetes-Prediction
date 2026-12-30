# Smart Diabetes Risk Prediction and
# Location-Based Healthcare Assistance System

## Project Overview

A web-based healthcare application that estimates
diabetes risk using BMI and additional health
parameters and helps users find nearby hospitals
through live location detection.

## Features

- User Registration and Login
- BMI Calculation
- ML-Based Diabetes Risk Prediction
- Health Recommendations
- Live Location Detection
- Nearby Diabetes Hospital Finder
- Interactive Maps and Navigation
- Health Assessment History

## Technologies Used

- Frontend: HTML, CSS, Bootstrap, JavaScript
- Backend: Java, Spring Boot
- Machine Learning: Python, Scikit-Learn
- Database: MySQL
- Maps: Leaflet, OpenStreetMap

## Installation

1. Clone the repository.
2. Install the required dependencies.
3. Configure the database.
4. Configure the backend.
5. Start the machine learning service.
6. Run the application.

## Developed By

G.Mohan Govind

---

## Project Structure

```
dia/
├── database/
│   └── schema.sql                 # MySQL schema (6 tables) + sample hospital seed data
├── ml-model/
│   ├── train_model.py             # Trains Logistic Regression, Decision Tree & Random Forest
│   ├── predict.py                 # Flask prediction API (port 5001) + CLI --sample check
│   ├── requirements.txt
│   └── README.md
├── backend/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/diabetes/
│       │   ├── config/            # Security, RestTemplate, DataInitializer
│       │   ├── controller/        # Auth, Profile, BMI, Diabetes, Assessments, Hospitals, Reminders, Admin, Health
│       │   ├── dto/
│       │   ├── entity/            # 6 JPA entities
│       │   ├── repository/
│       │   ├── security/          # JWT filter & UserDetailsService
│       │   └── service/           # Business logic + Haversine + ML client + Recommendations
│       └── resources/
│           ├── application.properties      # MySQL (default)
│           └── application-h2.properties   # Optional zero-setup H2 demo profile
├── frontend/
│   ├── index.html, login.html, register.html
│   ├── dashboard.html, profile.html, bmi.html, prediction.html
│   ├── hospitals.html, history.html, admin.html
│   ├── css/style.css
│   └── js/                        # api, auth, dashboard, profile, bmi, prediction, location, map, hospitals, history, admin
└── README.md
```

---

## Quick Start (Step-by-Step)

### 1. Database (MySQL — Default)
Open MySQL Workbench or CLI and run:
```sql
SOURCE database/schema.sql;
```
Set your MySQL credentials using environment variables (or edit `backend/src/main/resources/application.properties`):
- `DB_URL` (default: `jdbc:mysql://localhost:3306/diabetes_health_db?...`)
- `DB_USERNAME` (default: `root`)
- `DB_PASSWORD` (default: `root`)

> **Zero-Setup Demo Option (H2):** If you want to test immediately without configuring MySQL, run the backend with the `h2` profile:
> ```powershell
> mvn spring-boot:run "-Dspring-boot.run.profiles=h2"
> ```

### 2. Python ML Service (Port 5001)
```powershell
cd ml-model
python -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
python train_model.py
python predict.py
```
To test quickly from CLI without starting Flask: `python predict.py --sample`.

### 3. Spring Boot Backend (Port 8080)
```powershell
cd backend
mvn spring-boot:run
```
On first startup, `DataInitializer` seeds:
- **Admin account:** `admin@smartdiabetes.local` / `Admin@123` (change in production!)
- **Demo user account:** `demo@smartdiabetes.local` / `Demo@123`
- Sample hospital directory records (only if the `hospitals` table is empty)

### 4. Frontend
Serve the `frontend/` folder using any static server (e.g., VS Code Live Server, or Python):
```powershell
cd frontend
python -m http.server 5500
```
Open `http://localhost:5500` in your browser.

> Browser Geolocation works on `localhost` and HTTPS origins. If location access is denied, use the built-in city search or preset buttons.

---

## REST API Overview

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/auth/register` | Public | Register a new user (BCrypt hashed password) |
| POST | `/api/auth/login` | Public | Authenticate and receive JWT token |
| GET / PUT | `/api/profile` | User | Get or update personal health profile |
| POST | `/api/bmi/calculate` | Public / User | Compute BMI (WHO + Asian Indian); saves when authenticated & requested |
| POST | `/api/diabetes/predict` | User | Calls Python ML service, saves assessment, returns estimate + suggestions |
| GET | `/api/assessments/history` | User | Retrieve authenticated user's assessment history |
| GET | `/api/hospitals/nearby` | Public | Find hospitals within `radiusKm` (`lat`, `lng`, `verifiedOnly`) |
| GET | `/api/hospitals/{id}` | Public | Hospital details and verification status |
| GET / POST | `/api/reminders` | User | List or create health reminders |
| PATCH | `/api/reminders/{id}/status` | User | Update reminder status (`PENDING` / `DONE` / `CANCELLED`) |
| DELETE | `/api/reminders/{id}` | User | Delete reminder |
| GET | `/api/admin/stats` | Admin | Application usage statistics |
| GET | `/api/admin/users` | Admin | List registered users (no password hashes) |
| GET / POST / PUT / DELETE | `/api/admin/hospitals/**` | Admin | Manage hospital directory records |
| POST | `/api/admin/hospitals/{id}/services` | Admin | Add service to a hospital |
| PATCH | `/api/admin/services/{serviceId}/verify` | Admin | Verify or unverify specialist services |
| GET | `/api/health` | Public | Backend + Python ML service health status |

---

## Important Disclosures & Limitations

1. **Prototype ML Model — Not Clinically Validated:** If no custom validated CSV is placed at `ml-model/dataset/diabetes.csv`, `train_model.py` generates a synthetic classroom dataset. Neither a synthetic dataset nor the Pima Indians Diabetes dataset is clinically validated for Indian users.
2. **No Arbitrary Clinical Risk Cutoffs:** Prediction outputs return `"Model estimate"` and a continuous probability with contributing factors rather than unvalidated low/moderate/high clinical labels.
3. **Educational Guidance Only:** Lifestyle recommendations are general educational suggestions, not prescriptions or treatment plans.
4. **BMI Alone Is Insufficient:** Both WHO and Asian Indian risk thresholds are shown, with an explicit reminder not to judge diabetes risk from BMI alone.
5. **Independent Hospital Discovery & Verification Badges:** The hospital finder works without login or risk prediction, clearly separates **Verified Diabetes Specialist** listings from **General Hospital Listings** (including optional live OpenStreetMap Overpass entries), and does not permanently store user GPS coordinates.

---

## Implemented Modules Checklist
- [x] Module 1: User registration, login, logout, BCrypt hashing, JWT auth, profile
- [x] Module 2: Health parameters (required + optional clinical fields)
- [x] Module 3: BMI calculator (WHO + Asian Indian thresholds + history)
- [x] Module 4: Python Scikit-learn ML diabetes risk prediction microservice
- [x] Module 5: Educational health recommendation system
- [x] Module 6: Live geolocation detection + city search fallback
- [x] Module 7: Nearby hospital finder with specialist verification badges + optional Overpass API
- [x] Module 8: Leaflet + OpenStreetMap map, OSRM route display, Google Maps navigation
- [x] Module 9: Health history table, Chart.js progress chart, jsPDF report download
- [x] Module 10: Admin dashboard (stats, users, hospital CRUD, service verification)
