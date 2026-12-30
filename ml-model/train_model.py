"""
Smart Diabetes Risk Prediction System - ML Model Training Script
----------------------------------------------------------------
Trains and compares three classroom-friendly Scikit-learn models:
  1. Logistic Regression (interpretable baseline)
  2. Decision Tree (easy rule explanation)
  3. Random Forest (ensemble comparison)

IMPORTANT DISCLOSURE:
- If no external clinical CSV dataset is placed at dataset/diabetes.csv,
  this script generates a clearly labeled SYNTHETIC classroom prototype
  dataset so the end-to-end pipeline can be trained, evaluated, and tested.
- Neither a synthetic dataset nor the Pima Indians Diabetes dataset is
  clinically validated for Indian users or general patient populations.
- Model outputs represent educational estimates, NOT medical diagnoses or
  validated clinical risk categories.
"""

from __future__ import annotations

import json
import os
from datetime import datetime, timezone
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.ensemble import RandomForestClassifier
from sklearn.impute import SimpleImputer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (
    accuracy_score,
    confusion_matrix,
    f1_score,
    precision_score,
    recall_score,
    roc_auc_score,
)
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder, StandardScaler
from sklearn.tree import DecisionTreeClassifier

BASE_DIR = Path(__file__).resolve().parent
DATASET_DIR = BASE_DIR / "dataset"
DATASET_PATH = DATASET_DIR / "diabetes_prototype.csv"
MODEL_PATH = BASE_DIR / "model.pkl"
METADATA_PATH = BASE_DIR / "model_metadata.json"

NUMERIC_FEATURES = ["age", "bmi", "systolic_bp", "diastolic_bp", "glucose", "hba1c"]
CATEGORICAL_FEATURES = ["activity_level"]
BINARY_FEATURES = ["family_history"]
ALL_FEATURES = NUMERIC_FEATURES + BINARY_FEATURES + CATEGORICAL_FEATURES


def generate_synthetic_prototype_dataset(path: Path, n_samples: int = 1800, seed: int = 42) -> pd.DataFrame:
    """
    Generates a reproducible synthetic dataset for classroom prototype testing ONLY.
    Includes realistic missingness on optional lab fields (glucose, hba1c) and BP.
    """
    rng = np.random.default_rng(seed)

    age = np.clip(rng.normal(42, 14, n_samples), 18, 85).round(0)
    bmi = np.clip(rng.normal(25.2, 4.8, n_samples), 15.0, 48.0).round(2)
    family_history = rng.binomial(1, 0.36, n_samples)
    activity_level = rng.choice(["LOW", "MODERATE", "HIGH"], size=n_samples, p=[0.35, 0.43, 0.22])

    systolic_bp = np.clip(104 + 0.42 * age + 0.55 * (bmi - 22) + rng.normal(0, 11, n_samples), 85, 195).round(0)
    diastolic_bp = np.clip(68 + 0.20 * age + 0.30 * (bmi - 22) + rng.normal(0, 7, n_samples), 55, 120).round(0)

    # Underlying latent score to create correlated synthetic observations
    activity_adj = np.where(activity_level == "LOW", 0.55, np.where(activity_level == "MODERATE", 0.0, -0.50))
    latent = (
        -4.2
        + 0.045 * (age - 30)
        + 0.135 * (bmi - 22)
        + 0.85 * family_history
        + 0.018 * (systolic_bp - 115)
        + activity_adj
        + rng.normal(0, 0.75, n_samples)
    )

    glucose = np.clip(86 + 12.0 * np.maximum(latent + 1.5, 0) + rng.normal(0, 11, n_samples), 65, 260).round(1)
    hba1c = np.clip(4.9 + 0.021 * (glucose - 82) + rng.normal(0, 0.35, n_samples), 4.2, 11.8).round(2)

    # Synthetic outcome influenced by both lifestyle/history and lab indicators
    outcome_logit = latent + 0.032 * (glucose - 102) + 0.95 * (hba1c - 5.6) + rng.normal(0, 0.55, n_samples)
    outcome_prob = 1.0 / (1.0 + np.exp(-outcome_logit))
    outcome = rng.binomial(1, outcome_prob)

    # Inject missing values into optional clinical fields so the imputer learns cleanly
    glucose_with_nan = glucose.astype(float)
    hba1c_with_nan = hba1c.astype(float)
    sbp_with_nan = systolic_bp.astype(float)
    dbp_with_nan = diastolic_bp.astype(float)

    glucose_with_nan[rng.random(n_samples) < 0.35] = np.nan
    hba1c_with_nan[rng.random(n_samples) < 0.45] = np.nan
    sbp_with_nan[rng.random(n_samples) < 0.12] = np.nan
    dbp_with_nan[rng.random(n_samples) < 0.12] = np.nan

    df = pd.DataFrame(
        {
            "age": age,
            "bmi": bmi,
            "family_history": family_history,
            "activity_level": activity_level,
            "systolic_bp": sbp_with_nan,
            "diastolic_bp": dbp_with_nan,
            "glucose": glucose_with_nan,
            "hba1c": hba1c_with_nan,
            "outcome": outcome,
        }
    )

    path.parent.mkdir(parents=True, exist_ok=True)
    df.to_csv(path, index=False)
    print(f"[INFO] Generated SYNTHETIC classroom prototype dataset: {path} ({len(df)} rows)")
    return df


def load_dataset() -> tuple[pd.DataFrame, str]:
    custom_path = DATASET_DIR / "diabetes.csv"
    if custom_path.exists():
        print(f"[INFO] Loading user-supplied dataset: {custom_path}")
        df = pd.read_csv(custom_path)
        return df, "USER_SUPPLIED_DATASET (Verify clinical validation separately)"
    if DATASET_PATH.exists():
        print(f"[INFO] Loading existing prototype dataset: {DATASET_PATH}")
        df = pd.read_csv(DATASET_PATH)
        return df, "SYNTHETIC_CLASSROOM_PROTOTYPE (Not clinically validated)"
    df = generate_synthetic_prototype_dataset(DATASET_PATH)
    return df, "SYNTHETIC_CLASSROOM_PROTOTYPE (Not clinically validated)"


def build_preprocessor() -> ColumnTransformer:
    numeric_pipeline = Pipeline(
        steps=[
            ("imputer", SimpleImputer(strategy="median")),
            ("scaler", StandardScaler()),
        ]
    )
    binary_pipeline = Pipeline(
        steps=[
            ("imputer", SimpleImputer(strategy="most_frequent")),
        ]
    )
    categorical_pipeline = Pipeline(
        steps=[
            ("imputer", SimpleImputer(strategy="most_frequent")),
            ("encoder", OneHotEncoder(handle_unknown="ignore", categories=[["LOW", "MODERATE", "HIGH"]])),
        ]
    )
    return ColumnTransformer(
        transformers=[
            ("num", numeric_pipeline, NUMERIC_FEATURES),
            ("bin", binary_pipeline, BINARY_FEATURES),
            ("cat", categorical_pipeline, CATEGORICAL_FEATURES),
        ]
    )


def evaluate_model(name: str, model: Pipeline, X_test: pd.DataFrame, y_test: pd.Series) -> dict:
    y_pred = model.predict(X_test)
    y_prob = model.predict_proba(X_test)[:, 1]
    cm = confusion_matrix(y_test, y_pred)
    tn, fp, fn, tp = cm.ravel()

    metrics = {
        "model": name,
        "accuracy": round(float(accuracy_score(y_test, y_pred)), 4),
        "precision": round(float(precision_score(y_test, y_pred, zero_division=0)), 4),
        "recall": round(float(recall_score(y_test, y_pred, zero_division=0)), 4),
        "f1_score": round(float(f1_score(y_test, y_pred, zero_division=0)), 4),
        "roc_auc": round(float(roc_auc_score(y_test, y_prob)), 4),
        "confusion_matrix": {"tn": int(tn), "fp": int(fp), "fn": int(fn), "tp": int(tp)},
    }
    print(f"\n=== {name} ===")
    print(f"Accuracy : {metrics['accuracy']:.4f}")
    print(f"Precision: {metrics['precision']:.4f}")
    print(f"Recall   : {metrics['recall']:.4f}  (focus on minimizing false negatives: FN={fn})")
    print(f"F1-Score : {metrics['f1_score']:.4f}")
    print(f"ROC-AUC  : {metrics['roc_auc']:.4f}")
    print(f"Confusion Matrix [[TN, FP], [FN, TP]]: [[{tn}, {fp}], [{fn}, {tp}]]")
    return metrics


def main() -> None:
    df, dataset_source = load_dataset()
    missing_cols = [c for c in ALL_FEATURES + ["outcome"] if c not in df.columns]
    if missing_cols:
        raise ValueError(f"Dataset is missing required columns: {missing_cols}")

    X = df[ALL_FEATURES].copy()
    X["activity_level"] = X["activity_level"].astype(str).str.upper()
    X["family_history"] = X["family_history"].astype(int)
    y = df["outcome"].astype(int)

    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.2, random_state=42, stratify=y
    )

    candidates = {
        "Logistic Regression": LogisticRegression(max_iter=1000, random_state=42),
        "Decision Tree": DecisionTreeClassifier(max_depth=5, min_samples_leaf=15, random_state=42),
        "Random Forest": RandomForestClassifier(
            n_estimators=200, max_depth=8, min_samples_leaf=8, random_state=42
        ),
    }

    trained_models: dict[str, Pipeline] = {}
    all_metrics: list[dict] = []

    for name, estimator in candidates.items():
        pipeline = Pipeline(
            steps=[
                ("preprocessor", build_preprocessor()),
                ("classifier", estimator),
            ]
        )
        pipeline.fit(X_train, y_train)
        trained_models[name] = pipeline
        all_metrics.append(evaluate_model(name, pipeline, X_test, y_test))

    # Select model prioritizing ROC-AUC, then Recall (to limit false negatives)
    best_entry = max(all_metrics, key=lambda m: (m["roc_auc"], m["recall"]))
    best_name = best_entry["model"]
    best_model = trained_models[best_name]

    # Also compute dataset medians for transparent missing-field reporting
    feature_medians = {
        col: round(float(X_train[col].median()), 2) for col in NUMERIC_FEATURES
    }

    # Save the best model (and Logistic Regression coefficients if selected)
    model_version = f"prototype-v1-{best_name.lower().replace(' ', '-')}"
    joblib.dump(best_model, MODEL_PATH)

    metadata = {
        "model_version": model_version,
        "selected_model": best_name,
        "trained_at": datetime.now(timezone.utc).isoformat(),
        "dataset_source": dataset_source,
        "total_samples": int(len(df)),
        "train_samples": int(len(X_train)),
        "test_samples": int(len(X_test)),
        "features": ALL_FEATURES,
        "feature_medians": feature_medians,
        "metrics": best_entry,
        "model_comparison": all_metrics,
        "limitations": [
            "Trained for classroom/prototype demonstration only; NOT clinically validated.",
            "Not validated for Indian populations or any specific demographic group.",
            "Do NOT interpret model probability as a confirmed diagnosis or validated clinical risk category.",
            "Consult a qualified healthcare professional and use standard lab tests (FPG, HbA1c, OGTT) for screening.",
        ],
    }

    METADATA_PATH.write_text(json.dumps(metadata, indent=2), encoding="utf-8")

    print(f"\n[SAVED] Best model: {best_name} ({model_version}) -> {MODEL_PATH}")
    print(f"[SAVED] Evaluation metadata -> {METADATA_PATH}")
    print("[DISCLOSURE] Educational prototype model only — NOT for clinical diagnosis.")


if __name__ == "__main__":
    main()
