import numpy as np
from app.schemas.schemas import ScoringRequest


def calculate_emi(principal: float, annual_rate: float, tenure_months: int) -> float:
    if tenure_months <= 0 or principal <= 0:
        return 0.0
    monthly_rate = annual_rate / 12 / 100
    if monthly_rate == 0:
        return principal / tenure_months
    emi = principal * monthly_rate * (1 + monthly_rate) ** tenure_months
    emi /= ((1 + monthly_rate) ** tenure_months - 1)
    return round(emi, 2)


def encode_employment(employment_type: str) -> float:
    mapping = {"SALARIED": 0.0, "SELF_EMPLOYED": 1.0, "BUSINESS": 2.0}
    return mapping.get(employment_type.upper(), 1.0)


def encode_loan_type(loan_type: str) -> float:
    mapping = {"PERSONAL": 0.0, "HOME": 1.0, "AUTO": 2.0, "BUSINESS": 3.0, "EDUCATION": 4.0}
    return mapping.get(loan_type.upper(), 0.0)


def engineer_features(request: ScoringRequest) -> dict:
    cp = request.credit_profile
    liabilities = request.existing_liabilities

    total_existing_emi = sum(l.monthly_emi for l in liabilities)
    new_emi = calculate_emi(request.requested_amount, 12.0, request.requested_tenure_months)
    total_emi = total_existing_emi + new_emi

    foir = total_emi / max(request.monthly_income, 1)

    total_outstanding = cp.total_outstanding_debt + sum(l.outstanding_amount for l in liabilities)
    debt_to_income = total_outstanding / max(request.monthly_income * 12, 1)

    loan_to_income = request.requested_amount / max(request.monthly_income * 12, 1)

    return {
        "credit_score": float(cp.credit_score),
        "monthly_income": float(request.monthly_income),
        "foir": round(foir, 4),
        "loan_to_income": round(loan_to_income, 4),
        "debt_to_income": round(debt_to_income, 4),
        "employment_type_encoded": encode_employment(request.employment_type),
        "years_employed": float(request.years_employed),
        "delinquent_accounts": float(cp.delinquent_accounts),
        "dpd_90": float(cp.dpd_90),
        "dpd_60": float(cp.dpd_60),
        "credit_utilization": float(cp.credit_utilization_pct) / 100.0,
        "enquiries_6months": float(cp.enquiries_6months),
        "loan_type_encoded": encode_loan_type(request.loan_type),
        "applicant_age": float(request.applicant_age),
        "tenure_months": float(request.requested_tenure_months),
        "log_requested_amount": float(np.log1p(request.requested_amount)),
    }


FEATURE_NAMES = [
    "credit_score", "monthly_income", "foir", "loan_to_income",
    "debt_to_income", "employment_type_encoded", "years_employed",
    "delinquent_accounts", "dpd_90", "dpd_60", "credit_utilization",
    "enquiries_6months", "loan_type_encoded", "applicant_age",
    "tenure_months", "log_requested_amount",
]
