from fastapi import APIRouter, Depends

from app.schemas.prediction import SalaryPredictionRequest, SalaryPredictionResponse
from app.services.salary_service import predict_salary
from app.core.security import require_api_key

router = APIRouter()


@router.post("/salary-prediction", response_model=SalaryPredictionResponse, dependencies=[Depends(require_api_key)])
def salary_prediction(payload: SalaryPredictionRequest) -> SalaryPredictionResponse:
    return predict_salary(payload)
