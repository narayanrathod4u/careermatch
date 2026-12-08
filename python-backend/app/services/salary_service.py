import csv
from pathlib import Path

from app.schemas.prediction import SalaryPredictionRequest, SalaryPredictionResponse


DATASET_PATH = Path(__file__).resolve().parents[2] / "datasets" / "salaries.csv"
COUNTRY_CURRENCY = {
    "india": "INR",
    "united states": "USD",
    "usa": "USD",
    "uk": "GBP",
    "united kingdom": "GBP",
    "germany": "EUR",
    "france": "EUR",
    "canada": "CAD",
    "australia": "AUD",
}


def load_salary_rows() -> list[dict[str, str]]:
    if not DATASET_PATH.exists():
        return []
    with DATASET_PATH.open("r", encoding="utf-8", newline="") as handle:
        return list(csv.DictReader(handle))


def predict_salary(payload: SalaryPredictionRequest) -> SalaryPredictionResponse:
    title = " ".join(payload.job_title.lower().strip().replace("-", " ").split())
    country = payload.country.strip()
    country_key = country.lower()
    currency = (payload.currency or COUNTRY_CURRENCY.get(country_key, "")).strip().upper()

    matches = []
    for row in load_salary_rows():
        row_title = " ".join(row["job_title"].lower().strip().replace("-", " ").split())
        if row["country"].lower() == country_key and (
            title == row_title or title in row_title or row_title in title
        ):
            matches.append(row)

    if not matches:
        return SalaryPredictionResponse(
            job_title=payload.job_title,
            country=country,
            currency=currency or "UNSPECIFIED",
            estimated_low=None,
            estimated_high=None,
            estimate_basis="No verified or applicable salary row was found.",
            data_source="Initial sample dataset - not verified real-world salary data",
            confidence="insufficient_data",
        )

    requested_currency = (payload.currency or "").strip().upper()
    dataset_currency = matches[0]["currency"].upper()
    if requested_currency and requested_currency != dataset_currency:
        return SalaryPredictionResponse(
            job_title=payload.job_title,
            country=country,
            currency=requested_currency,
            estimated_low=None,
            estimated_high=None,
            estimate_basis=(
                f"Currency conversion from {dataset_currency} to {requested_currency} "
                "is not supported without a verified exchange-rate source."
            ),
            data_source="Initial sample dataset - not verified real-world salary data",
            confidence="unsupported_currency",
        )

    lows = [float(row["salary_low"]) for row in matches]
    highs = [float(row["salary_high"]) for row in matches]
    low = sum(lows) / len(lows)
    high = sum(highs) / len(highs)
    experience_factor = min(payload.experience_years / 20, 0.25)
    low *= 1 + experience_factor
    high *= 1 + experience_factor

    return SalaryPredictionResponse(
        job_title=payload.job_title,
        country=country,
        currency=matches[0]["currency"].upper(),
        estimated_low=round(low, 2),
        estimated_high=round(high, 2),
        estimate_basis=(
            f"Estimate uses {len(matches)} initial sample dataset row(s), "
            "matched by job title and country, with a capped experience adjustment."
        ),
        data_source="Initial sample dataset - not verified real-world salary data",
        confidence="sample_only",
    )
