from pydantic import BaseModel, Field
from typing import List, Optional, Any, Dict


class CreditProfile(BaseModel):
    credit_score: int = Field(..., ge=300, le=900)
    bureau_name: str = "CIBIL"
    delinquent_accounts: int = 0
    dpd_30: int = 0
    dpd_60: int = 0
    dpd_90: int = 0
    credit_utilization_pct: float = Field(0.0, ge=0, le=100)
    enquiries_6months: int = 0
    total_outstanding_debt: float = 0.0


class ExistingLiability(BaseModel):
    liability_type: str
    outstanding_amount: float = 0.0
    monthly_emi: float = 0.0


class ScoringRequest(BaseModel):
    application_id: str
    loan_type: str = "PERSONAL"
    requested_amount: float
    requested_tenure_months: int
    monthly_income: float
    employment_type: str = "SALARIED"
    years_employed: float = 0.0
    applicant_age: int = 35
    credit_profile: CreditProfile
    existing_liabilities: List[ExistingLiability] = []
    model_version: str = "v1.0"


class FeatureContribution(BaseModel):
    feature_name: str
    value: float
    contribution: float


class ScoringResponse(BaseModel):
    application_id: str
    risk_score: float
    risk_band: str
    recommendation: str
    approved_amount: Optional[float] = None
    interest_rate_pct: Optional[float] = None
    feature_contributions: List[Dict[str, Any]] = []
    rule_flags: List[str] = []
    model_version: str
    scored_at: str
