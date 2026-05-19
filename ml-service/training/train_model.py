"""
Train the Logistic Regression model for loan risk scoring.
Generates synthetic training data and saves model artifacts.

Usage:
    cd ml-service
    python training/train_model.py
"""

import os
import sys
import numpy as np
import pandas as pd
import joblib
from sklearn.linear_model import LogisticRegression
from sklearn.preprocessing import StandardScaler
from sklearn.model_selection import train_test_split
from sklearn.metrics import (
    roc_auc_score, classification_report, confusion_matrix,
    accuracy_score
)

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

MODEL_DIR = os.path.join(os.path.dirname(os.path.dirname(__file__)), "model")
os.makedirs(MODEL_DIR, exist_ok=True)

FEATURE_NAMES = [
    "credit_score", "monthly_income", "foir", "loan_to_income",
    "debt_to_income", "employment_type_encoded", "years_employed",
    "delinquent_accounts", "dpd_90", "dpd_60", "credit_utilization",
    "enquiries_6months", "loan_type_encoded", "applicant_age",
    "tenure_months", "log_requested_amount",
]

N_SAMPLES = 50_000
np.random.seed(42)


def generate_synthetic_data(n: int) -> pd.DataFrame:
    print(f"Generating {n:,} synthetic loan records...")

    # Credit score: bimodal distribution
    credit_scores = np.clip(
        np.where(
            np.random.rand(n) > 0.3,
            np.random.normal(720, 70, n),
            np.random.normal(580, 60, n)
        ), 300, 900
    ).astype(int)

    monthly_income = np.clip(
        np.random.lognormal(np.log(60000), 0.7, n), 15000, 500000
    )
    employment_type = np.random.choice([0.0, 1.0, 2.0], n, p=[0.60, 0.25, 0.15])
    years_employed = np.clip(np.random.exponential(4, n), 0, 30)
    requested_amount = np.clip(np.random.lognormal(np.log(400000), 0.8, n), 25000, 5_000_000)
    tenure_months = np.random.choice([12, 24, 36, 48, 60, 84, 120, 180, 240], n)
    loan_type = np.random.choice([0.0, 1.0, 2.0, 3.0, 4.0], n, p=[0.35, 0.25, 0.15, 0.15, 0.10])
    applicant_age = np.clip(np.random.normal(38, 9, n), 21, 65).astype(int)
    delinquent_accounts = np.random.choice([0, 0, 0, 0, 1, 2, 3], n)
    dpd_90 = np.where(np.random.rand(n) < 0.08, np.random.randint(1, 5, n), 0)
    dpd_60 = np.where(np.random.rand(n) < 0.12, np.random.randint(1, 5, n), 0)
    credit_utilization = np.clip(np.random.beta(2, 5, n) * 100, 0, 100)
    enquiries_6months = np.random.choice([0, 1, 2, 3, 4, 5, 6], n, p=[0.45, 0.25, 0.15, 0.08, 0.04, 0.02, 0.01])
    existing_emi = np.clip(monthly_income * np.random.beta(2, 8, n), 0, monthly_income * 0.7)

    # EMI calculation
    monthly_rate = 0.12 / 12
    new_emi = requested_amount * monthly_rate * (1 + monthly_rate) ** tenure_months
    new_emi /= ((1 + monthly_rate) ** tenure_months - 1)
    total_emi = existing_emi + new_emi
    foir = total_emi / np.maximum(monthly_income, 1)

    total_outstanding = np.clip(np.random.lognormal(np.log(300000), 1.0, n), 0, 10_000_000)
    debt_to_income = total_outstanding / np.maximum(monthly_income * 12, 1)
    loan_to_income = requested_amount / np.maximum(monthly_income * 12, 1)

    # Default probability model
    log_odds = (
        -3.0
        + (-0.008) * (credit_scores - 700)
        + 3.5 * foir
        + 0.5 * debt_to_income
        + 0.4 * (credit_utilization / 100)
        + 0.6 * delinquent_accounts
        + 2.0 * (dpd_90 > 0).astype(float)
        + 0.3 * enquiries_6months
        + (-0.15) * years_employed
        + 0.4 * (employment_type == 2).astype(float)
    )
    default_prob = 1 / (1 + np.exp(-log_odds))
    default_prob = np.clip(default_prob + np.random.normal(0, 0.05, n), 0.01, 0.99)
    y = (np.random.rand(n) < default_prob).astype(int)

    df = pd.DataFrame({
        "credit_score": credit_scores.astype(float),
        "monthly_income": monthly_income,
        "foir": foir,
        "loan_to_income": loan_to_income,
        "debt_to_income": debt_to_income,
        "employment_type_encoded": employment_type,
        "years_employed": years_employed,
        "delinquent_accounts": delinquent_accounts.astype(float),
        "dpd_90": dpd_90.astype(float),
        "dpd_60": dpd_60.astype(float),
        "credit_utilization": credit_utilization / 100,
        "enquiries_6months": enquiries_6months.astype(float),
        "loan_type_encoded": loan_type,
        "applicant_age": applicant_age.astype(float),
        "tenure_months": tenure_months.astype(float),
        "log_requested_amount": np.log1p(requested_amount),
        "default": y,
    })

    default_rate = y.mean() * 100
    print(f"  Default rate: {default_rate:.1f}%")
    print(f"  Credit score range: {credit_scores.min()} – {credit_scores.max()}")
    print(f"  FOIR range: {foir.min():.2f} – {foir.max():.2f}")
    return df


def train():
    df = generate_synthetic_data(N_SAMPLES)

    X = df[FEATURE_NAMES].values
    y = df["default"].values

    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.2, random_state=42, stratify=y
    )

    print(f"\nTraining set: {len(X_train):,} | Test set: {len(X_test):,}")

    # Scale
    scaler = StandardScaler()
    X_train_scaled = scaler.fit_transform(X_train)
    X_test_scaled = scaler.transform(X_test)

    # Train
    print("Training Logistic Regression model...")
    model = LogisticRegression(
        max_iter=1000,
        class_weight="balanced",
        C=1.0,
        solver="lbfgs",
        random_state=42,
    )
    model.fit(X_train_scaled, y_train)

    # Evaluate
    y_pred = model.predict(X_test_scaled)
    y_prob = model.predict_proba(X_test_scaled)[:, 1]

    auc = roc_auc_score(y_test, y_prob)
    acc = accuracy_score(y_test, y_pred)

    print("\n" + "=" * 50)
    print("MODEL CARD — Loan Risk Scoring Engine v1.0")
    print("=" * 50)
    print(f"  Algorithm      : Logistic Regression (class_weight=balanced)")
    print(f"  Training size  : {len(X_train):,} records")
    print(f"  Test size      : {len(X_test):,} records")
    print(f"  AUC-ROC        : {auc:.4f}")
    print(f"  Accuracy       : {acc:.4f}")
    print()
    print("Classification Report (Test Set):")
    print(classification_report(y_test, y_pred, target_names=["No Default", "Default"]))

    print("\nTop Feature Importance (|coefficient|):")
    coef_importance = sorted(
        zip(FEATURE_NAMES, abs(model.coef_[0])), key=lambda x: x[1], reverse=True
    )
    for feat, imp in coef_importance[:8]:
        bar = "█" * int(imp * 20)
        print(f"  {feat:<35} {imp:.4f} {bar}")

    # Save artifacts
    model_path = os.path.join(MODEL_DIR, "model.pkl")
    scaler_path = os.path.join(MODEL_DIR, "scaler.pkl")
    joblib.dump(model, model_path)
    joblib.dump(scaler, scaler_path)
    print(f"\n✅ Model saved to  : {model_path}")
    print(f"✅ Scaler saved to : {scaler_path}")
    print("=" * 50)


if __name__ == "__main__":
    train()
