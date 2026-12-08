from pathlib import Path

import pandas as pd
from sklearn.linear_model import LinearRegression


def load_salary_training_data(dataset_path: Path) -> pd.DataFrame:
    if not dataset_path.exists():
        raise FileNotFoundError(f"Salary dataset not found: {dataset_path}")
    return pd.read_csv(dataset_path)


def train_salary_model(dataset_path: Path) -> tuple[LinearRegression, dict[str, float]]:
    """Train a simple illustrative model; it does not override verified-data checks."""
    data = load_salary_training_data(dataset_path)
    required = {"salary_low", "salary_high"}
    if not required.issubset(data.columns):
        raise ValueError("Salary dataset must contain salary_low and salary_high.")
    features = pd.DataFrame({"row_number": range(len(data))})
    target = data["salary_high"].astype(float)
    model = LinearRegression().fit(features, target)
    return model, {"training_rows": float(len(data))}
