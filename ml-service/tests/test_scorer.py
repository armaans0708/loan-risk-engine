import sys
import os
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

import pytest
from app.schemas.schemas import ScoringRequest, CreditProfile, ExistingLiability
from app.models.scorer import HybridLoanScorer
from app.models.features import engineer_features, calculate_emi


def make_request(credit_score=720, monthly_income=80000, requested_amount=500000,
                  tenure=36, foir_emi=10000, dpd_90=0, employment="SALARIED",
                  years_employed=3.0, enquiries=1, delinquent=0) -> ScoringRequest:
    return ScoringRequest(
        application_id="test-app-001",
        loan_type="PERSONAL",
        requested_amount=requested_amount,
        requested_tenure_months=tenure,
        monthly_income=monthly_income,
        employment_type=employment,
        years_employed=years_employed,
        applicant_age=32,
        credit_profile=CreditProfile(
            credit_score=credit_score,
            bureau_name="CIBIL",
            delinquent_accounts=delinquent,
            dpd_30=0, dpd_60=0, dpd_90=dpd_90,
            credit_utilization_pct=30.0,
            enquiries_6months=enquiries,
            total_outstanding_debt=200000,
        ),
        existing_liabilities=[
            ExistingLiability(liability_type="CAR_LOAN", outstanding_amount=200000, monthly_emi=foir_emi)
        ]
    )


scorer = HybridLoanScorer()


class TestBusinessRules:
    def test_low_cibil_hard_reject(self):
        req = make_request(credit_score=520)
        flags, decision = scorer.apply_business_rules(req)
        assert decision == "REJECT"
        assert "CRITICAL_LOW_CIBIL" in flags

    def test_dpd90_hard_reject(self):
        req = make_request(dpd_90=2)
        flags, decision = scorer.apply_business_rules(req)
        assert decision == "REJECT"
        assert "DPD_90_VIOLATION" in flags

    def test_high_foir_hard_reject(self):
        # FOIR > 65%: monthly_income=50000, existing_emi=30000, requested 500k over 36mo
        req = make_request(monthly_income=50000, foir_emi=30000, requested_amount=500000)
        flags, decision = scorer.apply_business_rules(req)
        assert decision == "REJECT"
        assert "FOIR_EXCEED_65PCT" in flags

    def test_good_applicant_no_hard_reject(self):
        req = make_request(credit_score=780, monthly_income=150000, foir_emi=5000)
        flags, decision = scorer.apply_business_rules(req)
        assert decision is None

    def test_low_cibil_warning_flag(self):
        req = make_request(credit_score=620)
        flags, decision = scorer.apply_business_rules(req)
        assert decision is None
        assert "LOW_CIBIL_SCORE" in flags

    def test_high_enquiries_flag(self):
        req = make_request(enquiries=6)
        flags, decision = scorer.apply_business_rules(req)
        assert "HIGH_CREDIT_ENQUIRIES" in flags


class TestScoring:
    def test_good_applicant_approve(self):
        req = make_request(credit_score=800, monthly_income=200000, foir_emi=5000)
        result = scorer.predict(req)
        assert result.recommendation in ("APPROVE", "REVIEW")
        assert result.risk_score < 0.75

    def test_very_low_cibil_reject(self):
        req = make_request(credit_score=490)
        result = scorer.predict(req)
        assert result.recommendation == "REJECT"
        assert result.risk_band == "VERY_HIGH"

    def test_dpd90_reject(self):
        req = make_request(dpd_90=1)
        result = scorer.predict(req)
        assert result.recommendation == "REJECT"

    def test_response_fields_populated(self):
        req = make_request(credit_score=720)
        result = scorer.predict(req)
        assert result.application_id == "test-app-001"
        assert result.model_version is not None
        assert result.scored_at is not None
        assert result.risk_band in ("LOW", "MEDIUM", "HIGH", "VERY_HIGH")
        assert result.recommendation in ("APPROVE", "REVIEW", "REJECT")
        assert 0.0 <= result.risk_score <= 1.0

    def test_approved_application_has_offer(self):
        req = make_request(credit_score=810, monthly_income=300000, foir_emi=3000)
        result = scorer.predict(req)
        if result.recommendation == "APPROVE":
            assert result.approved_amount is not None
            assert result.interest_rate_pct is not None

    def test_rejected_application_no_offer(self):
        req = make_request(credit_score=490)
        result = scorer.predict(req)
        assert result.approved_amount is None


class TestFeatureEngineering:
    def test_foir_calculated_correctly(self):
        req = make_request(monthly_income=100000, foir_emi=15000, requested_amount=500000, tenure=36)
        features = engineer_features(req)
        new_emi = calculate_emi(500000, 12.0, 36)
        expected_foir = (15000 + new_emi) / 100000
        assert abs(features["foir"] - expected_foir) < 0.01

    def test_emi_calculation(self):
        emi = calculate_emi(500000, 12.0, 36)
        assert 15000 < emi < 20000  # Reasonable range for 5L, 36mo at 12%

    def test_all_features_present(self):
        from app.models.features import FEATURE_NAMES
        req = make_request()
        features = engineer_features(req)
        for f in FEATURE_NAMES:
            assert f in features, f"Missing feature: {f}"
