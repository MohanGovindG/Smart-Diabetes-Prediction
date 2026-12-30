# ML Model Service — Smart Diabetes Risk Prediction System

## Setup
```bash
cd ml-model
python -m venv .venv
# Windows PowerShell:
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

## Train & Evaluate Models
```bash
python train_model.py
```
This trains and compares:
- Logistic Regression
- Decision Tree
- Random Forest

It logs **Accuracy, Precision, Recall, F1-Score, ROC-AUC, and the Confusion Matrix** (highlighting false negatives) and saves:
- `model.pkl` — best scikit-learn pipeline (imputer + scaler/encoder + classifier)
- `model_metadata.json` — model comparison metrics, medians, dataset source, and limitations

To train on your own validated CSV dataset, place it at `ml-model/dataset/diabetes.csv` with columns:
`age,bmi,family_history,activity_level,systolic_bp,diastolic_bp,glucose,hba1c,outcome`.

## Run Prediction API
```bash
python predict.py
```
Default endpoint: `http://localhost:5001`
- `GET /health`
- `GET /model-info`
- `POST /predict`

Quick CLI check:
```bash
python predict.py --sample
```

## Important Limitations & Disclosures
- If no external clinical CSV is provided, `train_model.py` generates a **synthetic classroom prototype dataset** (`dataset/diabetes_prototype.csv`).
- Neither a synthetic dataset nor the Pima Indians Diabetes dataset is clinically validated for Indian users.
- The API deliberately returns `"result": "Model estimate"` and a probability **without** arbitrary low/moderate/high clinical risk cutoffs.
