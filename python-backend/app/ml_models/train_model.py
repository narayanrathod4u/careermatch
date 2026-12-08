import argparse
from pathlib import Path

import joblib

from app.ml_models.salary_model import train_salary_model


def train_models(dataset_dir: Path, output_dir: Path) -> None:
    output_dir.mkdir(parents=True, exist_ok=True)
    model, metadata = train_salary_model(dataset_dir / "salaries.csv")
    joblib.dump(model, output_dir / "salary_model.joblib")
    joblib.dump(metadata, output_dir / "salary_model_metadata.joblib")
    print(f"Saved sample salary model metadata: {metadata}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--datasets", type=Path, default=Path("datasets"))
    parser.add_argument("--output", type=Path, default=Path("trained_models"))
    arguments = parser.parse_args()
    train_models(arguments.datasets, arguments.output)
