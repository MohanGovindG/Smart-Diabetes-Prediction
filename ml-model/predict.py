"""
Smart Diabetes Risk Prediction System - Python ML Prediction Service
--------------------------------------------------------------------
Exposes a lightweight Flask REST API consumed by the Spring Boot backend.

Endpoints:
  GET  /health      -> Service health & model readiness
  GET  /model-info  -> Selected algorithm, evaluation metrics, limitations
  POST /predict     -> Returns an educational model estimate + contributing factors

Can also be invoked from CLI for quick testing:
  python predict.py --sample

IMPORTANT:
- Does NOT assign arbitrary clinical risk categories (e.g. Low/Moderate/High)
  unless supported by a clinically validated guideline.
- Returns "Model estimate" with an educational disclaimer and factor summary.
"""

from __future__ import annotations

import argparse
import json
import os
from pathlib import Path
from typing import Any

import joblib
import numpy as np
import pandas as pd
from flask import Flask, jsonify, request
from flask_cors import CORS

BASE_DIR = Path(__file__).resolve().parent
MODEL_PATH = BASE_DIR / "model.pkl"
METADATA_PATH = BASE_DIR / "model_metadata.json"

app = Flask(__name__)
CORS(app)

_model = None
_metadata: dict[str, Any] = {}


def load_artifacts() -> None:
    global _model, _metadata
    if MODEL_PATH.exists():
        _model = joblib.load(MODEL_PATH)
    else:
        _model = None
    if METADATA_PATH.exists():
        _metadata = json.loads(METADATA_PATH.read_text(encoding="utf-8"))
    else:
        _metadata = {
            "model_version": "unavailable",
            "selected_model": None,
            "limitations": [
                "Model artifact not found. Run `python train_model.py` first."
            ],
        }


def _to_optional_float(value: Any) -> float | None:
    if value is None or value == "":
        return None
    try:
        return float(value)
    except (TypeError, ValueError):
        return None


def _build_contributing_factors(payload: dict[str, Any]) -> list[str]:
    """
    Produces human-readable explanations of notable input features.
    These explain the inputs provided, not a clinical diagnosis.
    """
    factors: list[str] = []
    age = float(payload["age"])
    bmi = float(payload["bmi"])
    family_history = bool(payload["family_history"])
    activity = str(payload["activity_level"]).upper()
    sbp = payload.get("systolic_bp")
    dbp = payload.get("diastolic_bp")
    glucose = payload.get("glucose")
    hba1c = payload.get("hba1c")

    if age >= 45:
        factors.append(f"Age ({int(age)} years) is an important screening factor.")
    elif age >= 30:
        factors.append(f"Age ({int(age)} years) — periodic metabolic screening is often discussed starting around age 30–35 in higher-risk populations.")

    if bmi >= 25.0:
        factors.append(f"BMI ({bmi:.1f}) is above 25.0 kg/m² (above both conventional healthy-weight and Asian Indian thresholds).")
    elif bmi >= 23.0:
        factors.append(f"BMI ({bmi:.1f}) is within the conventional healthy range (18.5–24.9) but above the Asian Indian risk threshold (23.0 kg/m²).")
    elif bmi < 18.5:
        factors.append(f"BMI ({bmi:.1f}) is below 18.5 kg/m² (underweight range).")
    else:
        factors.append(f"BMI ({bmi:.1f}) is within both conventional and Asian Indian healthy ranges.")

    if family_history:
        factors.append("Reported family history of diabetes increases baseline screening priority.")

    if activity == "LOW":
        factors.append("Low physical activity level is associated with higher metabolic risk.")
    elif activity == "HIGH":
        factors.append("High physical activity level is generally protective for metabolic health.")

    if sbp is not None and dbp is not None:
        if sbp >= 140 or dbp >= 90:
            factors.append(f"Reported blood pressure ({int(sbp)}/{int(dbp)} mmHg) is elevated; consider medical follow-up.")
        elif sbp >= 130 or dbp >= 80:
            factors.append(f"Reported blood pressure ({int(sbp)}/{int(dbp)} mmHg) is above optimal levels.")

    if glucose is not None:
        factors.append(f"Fasting blood glucose ({glucose:.1f} mg/dL) was included in the model input.")
        if glucose >= 100:
            factors.append("Elevated fasting glucose should be reviewed with a qualified healthcare professional.")
    else:
        factors.append("Fasting blood glucose was not provided; the model imputed the dataset median, which reduces estimate precision.")

    if hba1c is not None:
        factors.append(f"HbA1c ({hba1c:.2f}%) was included in the model input.")
        if hba1c >= 5.7:
            factors.append("HbA1c at or above 5.7% should be discussed with a doctor for proper clinical screening.")
    else:
        factors.append("HbA1c was not provided; the model imputed the dataset median, which reduces estimate precision.")

    return factors


def run_prediction(data: dict[str, Any]) -> tuple[dict[str, Any], int]:
    if _model is None:
        return (
            {
                "predictionAvailable": False,
                "result": "Unavailable",
                "message": "ML model artifact (model.pkl) is not loaded. Run train_model.py first.",
            },
            503,
        )

    age = _to_optional_float(data.get("age"))
    bmi = _to_optional_float(data.get("bmi"))
    if age is None or age < 1 or age > 120:
        return ({"predictionAvailable": False, "message": "Valid age (1–120) is required."}, 400)
    if bmi is None or bmi < 8 or bmi > 90:
        return ({"predictionAvailable": False, "message": "Valid BMI (8–90) is required."}, 400)

    family_history = bool(data.get("familyHistory", data.get("family_history", False)))
    activity_raw = str(data.get("activityLevel", data.get("activity_level", "MODERATE"))).upper()
    if activity_raw not in {"LOW", "MODERATE", "HIGH"}:
        activity_raw = "MODERATE"

    sbp = _to_optional_float(data.get("systolicBP", data.get("systolic_bp")))
    dbp = _to_optional_float(data.get("diastolicBP", data.get("diastolic_bp")))
    glucose = _to_optional_float(data.get("glucose"))
    hba1c = _to_optional_float(data.get("hba1c"))

    missing_optional_fields = []
    if sbp is None:
        missing_optional_fields.append("systolicBP")
    if dbp is None:
        missing_optional_fields.append("diastolicBP")
    if glucose is None:
        missing_optional_fields.append("glucose")
    if hba1c is None:
        missing_optional_fields.append("hba1c")

    row = pd.DataFrame(
        [
            {
                "age": age,
                "bmi": bmi,
                "family_history": 1 if family_history else 0,
                "activity_level": activity_raw,
                "systolic_bp": sbp if sbp is not None else np.nan,
                "diastolic_bp": dbp if dbp is not None else np.nan,
                "glucose": glucose if glucose is not None else np.nan,
                "hba1c": hba1c if hba1c is not None else np.nan,
            }
        ]
    )

    prob = float(_model.predict_proba(row)[0, 1])
    prob = round(min(max(prob, 0.0), 1.0), 5)

    factors = _build_contributing_factors(
        {
            "age": age,
            "bmi": bmi,
            "family_history": family_history,
            "activity_level": activity_raw,
            "systolic_bp": sbp,
            "diastolic_bp": dbp,
            "glucose": glucose,
            "hba1c": hba1c,
        }
    )

    next_steps = [
        "Discuss this educational estimate and your personal health history with a qualified doctor.",
        "If not recently checked, consider standard clinical screening tests (fasting plasma glucose or HbA1c).",
        "Maintain regular physical activity, a balanced diet, and limit sugary beverages.",
    ]
    if glucose is not None and glucose >= 126:
        next_steps.insert(0, "Your entered fasting glucose is elevated; prompt review by a physician is strongly advised.")
    if hba1c is not None and hba1c >= 6.5:
        next_steps.insert(0, "Your entered HbA1c is elevated; prompt review by a physician is strongly advised.")

    response = {
        "predictionAvailable": True,
        "riskProbability": prob,
        "result": "Model estimate",
        "modelVersion": _metadata.get("model_version", "prototype-v1"),
        "selectedModel": _metadata.get("selected_model", "Unknown"),
        "datasetSource": _metadata.get("dataset_source", "PROTOTYPE"),
        "missingOptionalFields": missing_optional_fields,
        "contributingFactors": factors,
        "nextSteps": next_steps,
        "disclaimer": (
            "This is an educational model estimate generated by a prototype machine learning model, "
            "NOT a clinical risk category or medical diagnosis. It is not clinically validated for Indian "
            "users or general patient populations."
        ),
        "message": "This is an educational risk estimate, not a diagnosis.",
    }
    return response, 200


@app.route("/health", methods=["GET"])
def health():
    return jsonify(
        {
            "status": "UP" if _model is not None else "MODEL_MISSING",
            "modelLoaded": _model is not None,
            "modelVersion": _metadata.get("model_version"),
            "selectedModel": _metadata.get("selected_model"),
        }
    )


@app.route("/model-info", methods=["GET"])
def model_info():
    return jsonify(_metadata)


@app.route("/predict", methods=["POST"])
def predict():
    data = request.get_json(silent=True) or {}
    response, status = run_prediction(data)
    return jsonify(response), status


def main() -> None:
    parser = argparse.ArgumentParser(description="Smart Diabetes ML Prediction Service")
    parser.add_argument("--sample", action="store_true", help="Run a single sample prediction and exit")
    parser.add_argument("--host", default=os.environ.get("ML_HOST", "0.0.0.0"))
    parser.add_argument("--port", type=int, default=int(os.environ.get("ML_PORT", "5001")))
    args = parser.parse_args()

    load_artifacts()

    if args.sample:
        sample = {
            "age": 35,
            "bmi": 24.5,
            "familyHistory": True,
            "systolicBP": 125,
            "diastolicBP": 80,
            "activityLevel": "MODERATE",
            "glucose": None,
            "hba1c": None,
        }
        result, code = run_prediction(sample)
        print(f"HTTP {code}")
        print(json.dumps(result, indent=2))
        return

    print(f"[INFO] Starting Diabetes ML Service on http://{args.host}:{args.port} (modelLoaded={_model is not None})")
    app.run(host=args.host, port=args.port, debug=False)


if __name__ == "__main__":
    main()
