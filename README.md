# Loan Eligibility & Risk Scoring Engine

A production-grade automated loan processing system with ML-powered risk scoring, full audit trails, and role-based dashboards.

## Architecture

```
┌─────────────────┐     ┌──────────────────┐     ┌─────────────────┐
│   React Frontend │────▶│  Spring Boot API  │────▶│  Python ML Svc  │
│   (Port 3000)   │     │   (Port 8080)     │     │   (Port 8000)   │
└─────────────────┘     └────────┬─────────┘     └─────────────────┘
                                  │
                         ┌────────▼─────────┐
                         │   PostgreSQL 15   │
                         │   (Port 5432)    │
                         └──────────────────┘
```

## Prerequisites

- Java 17+
- Python 3.11+
- Node.js 18+
- Docker & Docker Compose
- PostgreSQL 15 (if running locally)

## Quick Start (Docker)

```bash
# 1. Clone the repo
git clone https://github.com/YOUR_USERNAME/loan-risk-engine.git
cd loan-risk-engine

# 2. Train the ML model first
cd ml-service
python -m venv venv && source venv/bin/activate  # Windows: venv\Scripts\activate
pip install -r requirements.txt
python training/train_model.py
cd ..

# 3. Start all services
docker-compose up --build

# 4. Access the app
# Frontend:  http://localhost:3000
# API Docs:  http://localhost:8080/swagger-ui.html
# ML Health: http://localhost:8000/health
```

## Local Development

### Backend (Spring Boot)
```bash
cd backend
# Copy env file
cp .env.example .env
# Edit .env with your DB credentials

mvn spring-boot:run -Dspring-boot.run.profiles=local
```

### ML Service
```bash
cd ml-service
python -m venv venv
source venv/bin/activate
pip install -r requirements.txt
python training/train_model.py   # Train model first
uvicorn app.main:app --reload --port 8000
```

### Frontend
```bash
cd frontend
cp .env.example .env.local
npm install
npm start
```

## Default Users

| Username | Password | Role |
|---|---|---|
| admin | Admin@123 | ADMIN |
| manager1 | Manager@123 | MANAGER |
| officer1 | Officer@123 | LOAN_OFFICER |

## API Endpoints

| Method | Endpoint | Description | Roles |
|---|---|---|---|
| POST | /api/v1/auth/login | Login | Public |
| POST | /api/v1/applications | Submit application | OFFICER, MANAGER |
| GET | /api/v1/applications | List applications | OFFICER, MANAGER |
| GET | /api/v1/applications/{id} | Get application | OFFICER, MANAGER |
| POST | /api/v1/applications/{id}/score | Trigger scoring | OFFICER, MANAGER |
| POST | /api/v1/applications/{id}/decide | Manual decision | MANAGER |
| GET | /api/v1/dashboard/summary | Dashboard summary | MANAGER |
| GET | /api/v1/dashboard/risk-distribution | Risk chart data | MANAGER |
| GET | /api/v1/dashboard/approval-trends | Trend data | MANAGER |

## ML Model

- **Algorithm**: Logistic Regression + Rule-based Hybrid
- **Features**: Credit score, FOIR, Debt-to-Income ratio, Employment type, DPD history
- **Output**: Risk score (0-1), Risk band (LOW/MEDIUM/HIGH/VERY_HIGH), Recommendation (APPROVE/REVIEW/REJECT)
- **Hard rules**: CIBIL < 550 → Reject, DPD 90 > 0 → Reject, FOIR > 65% → Reject

## Running Tests

```bash
# Backend
cd backend && mvn test

# ML Service
cd ml-service && pytest tests/ -v

# Frontend
cd frontend && npm test
```

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.2, Spring Security, JWT |
| Database | PostgreSQL 15, Flyway migrations |
| ML Service | Python 3.11, FastAPI, scikit-learn |
| Frontend | React 18, Recharts, TailwindCSS, React Query |
| DevOps | Docker, Docker Compose, GitHub Actions |
