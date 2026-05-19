import os
import joblib
import numpy as np
from datetime import datetime, timezone
from typing import List, Optional, Tuple
from app.schemas.schemas import ScoringRequest, ScoringResponse
from app.models.features import engineer_features, calculate_emi, FEATURE_NAMES


MODEL_DIR = os.environ.get("MODEL_PATH", os.path.join(os.path.dirname(__file__), "../../model"))


class HybridLoanScorer:
    def __init__(self):
        self.model = None
        self.scaler = None
        self.model_version = "v1.0"
        self.feature_names = FEATURE_NAMES
        self._load_model()

    def _load_model(self):
        model_path = os.path.join(MODEL_DIR, "model.pkl")
        scaler_path = os.path.join(MODEL_DIR, "scaler.pkl")
        try:
            self.model = joblib.load(model_path)
            self.scaler = joblib.load(scaler_path)
            print(f"[Scorer] Model loaded from {model_path}")
        except FileNotFoundError:
            print("[Scorer] WARNING: Model files not found. Run training/train_model.py first.")
            self.model = None
            self.scaler = None

    def apply_business_rules(self, request: ScoringRequest) -> Tuple[List[str], Optional[str]]:
        flags = []
        cp = request.credit_profile

        # Hard reject rules
        if cp.credit_score < 550:
            return ["CRITICAL_LOW_CIBIL"], "REJECT"
        if cp.dpd_90 > 0:
            return ["DPD_90_VIOLATION"], "REJECT"

        # Calculate FOIR for rule checks
        total_emi = sum(l.monthly_emi for l in request.existing_liabilities)
        new_emi = calculate_emi(request.requested_amount, 12.0, request.requested_tenure_months)
        foir = (total_emi + new_emi) / max(request.monthly_income, 1)

        if foir > 0.65:
            return flags + ["FOIR_EXCEED_65PCT"], "REJECT"

        # Warning flags (don't auto-reject)
        if cp.credit_score < 650:
            flags.append("LOW_CIBIL_SCORE")
        if foir > 0.50:
            flags.append("ELEVATED_FOIR")
        if cp.credit_utilization_pct > 75:
            flags.append("HIGH_CREDIT_UTILIZATION")
        if cp.enquiries_6months > 4:
            flags.append("HIGH_CREDIT_ENQUIRIES")
        if cp.delinquent_accounts > 0:
            flags.append("HAS_DELINQUENT_ACCOUNTS")
        if request.applicant_age < 21 or request.applicant_age > 65:
            flags.append("AGE_OUTSIDE_PREFERRED_RANGE")
        if request.employment_type == "SALARIED" and request.years_employed < 1.0:
            flags.append("INSUFFICIENT_EMPLOYMENT_HISTORY")

        return flags, None

    def _compute_contributions(self, features: dict, scaled_array: np.ndarray) -> List[dict]:
        contributions = []
        if self.model is None:
            return contributions
        try:
            coef = self.model.coef_[0]
            for i, name in enumerate(self.feature_names):
                contrib = float(coef[i] * scaled_array[0][i])
                contributions.append({
                    "feature_name": name,
                    "value": round(float(features[name]), 4),
                    "contribution": round(contrib, 4),
                })
            contributions.sort(key=lambda x: abs(x["contribution"]), reverse=True)
        except Exception:
            pass
        return contributions[:8]  # top 8 drivers

    def _classify_risk(self, score: float) -> Tuple[str, str]:
        if score < 0.25:
            return "LOW", "APPROVE"
        elif score < 0.50:
            return "MEDIUM", "APPROVE"
        elif score < 0.75:
            return "HIGH", "REVIEW"
        else:
            return "VERY_HIGH", "REJECT"

    def _calculate_offer(self, request: ScoringRequest, risk_band: str) -> Tuple[Optional[float], Optional[float]]:
        rate_map = {"LOW": 10.5, "MEDIUM": 12.5, "HIGH": 15.0, "VERY_HIGH": None}
        haircut_map = {"LOW": 1.0, "MEDIUM": 0.95, "HIGH": 0.85, "VERY_HIGH": 0.0}
        rate = rate_map.get(risk_band)
        haircut = haircut_map.get(risk_band, 0.0)
        if rate is None:
            return None, None
        approved = round(request.requested_amount * haircut, 2)
        return approved, rate

    def predict(self, request: ScoringRequest) -> ScoringResponse:
        # Step 1: Business rules
        rule_flags, hard_decision = self.apply_business_rules(request)

        if hard_decision == "REJECT":
            approved_amount, interest_rate = None, None
            return ScoringResponse(
                application_id=request.application_id,
                risk_score=round(0.92, 4),
                risk_band="VERY_HIGH",
                recommendation="REJECT",
                approved_amount=None,
                interest_rate_pct=None,
                feature_contributions=[],
                rule_flags=rule_flags,
                model_version=self.model_version,
                scored_at=datetime.now(timezone.utc).isoformat(),
            )

        # Step 2: ML prediction
        features = engineer_features(request)
        feature_array = np.array([[features[f] for f in self.feature_names]])

        if self.model is not None and self.scaler is not None:
            try:
                scaled = self.scaler.transform(feature_array)
                risk_score = float(self.model.predict_proba(scaled)[0][1])
                contributions = self._compute_contributions(features, scaled)
            except Exception as e:
                print(f"[Scorer] ML prediction error: {e}, falling back to rules")
                risk_score = self._rule_based_score(features)
                contributions = []
        else:
            risk_score = self._rule_based_score(features)
            contributions = []
            rule_flags.append("ML_MODEL_UNAVAILABLE")

        # Step 3: Apply rule-based score adjustments
        if "ELEVATED_FOIR" in rule_flags:
            risk_score = min(risk_score + 0.08, 1.0)
        if "HIGH_CREDIT_ENQUIRIES" in rule_flags:
            risk_score = min(risk_score + 0.05, 1.0)
        if "HAS_DELINQUENT_ACCOUNTS" in rule_flags:
            risk_score = min(risk_score + 0.10, 1.0)

        risk_score = round(risk_score, 4)

        # Step 4: Band and recommendation
        risk_band, recommendation = self._classify_risk(risk_score)

        # Step 5: Offer terms
        approved_amount, interest_rate = self._calculate_offer(request, risk_band)

        return ScoringResponse(
            application_id=request.application_id,
            risk_score=risk_score,
            risk_band=risk_band,
            recommendation=recommendation,
            approved_amount=approved_amount,
            interest_rate_pct=interest_rate,
            feature_contributions=contributions,
            rule_flags=rule_flags,
            model_version=self.model_version,
            scored_at=datetime.now(timezone.utc).isoformat(),
        )

    def _rule_based_score(self, features: dict) -> float:
        score = 0.5
        credit_score = features["credit_score"]
        if credit_score >= 800:
            score -= 0.25
        elif credit_score >= 750:
            score -= 0.15
        elif credit_score >= 700:
            score -= 0.05
        elif credit_score < 650:
            score += 0.15
        elif credit_score < 600:
            score += 0.30

        foir = features["foir"]
        if foir > 0.55:
            score += 0.15
        elif foir > 0.45:
            score += 0.08
        elif foir < 0.30:
            score -= 0.10

        if features["dpd_90"] > 0:
            score += 0.30
        if features["delinquent_accounts"] > 0:
            score += 0.15

        return max(0.0, min(1.0, score))
