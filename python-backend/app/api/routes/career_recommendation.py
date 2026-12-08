from fastapi import APIRouter, Depends

from app.schemas.prediction import CareerRecommendationRequest, CareerRecommendationResponse
from app.services.career_service import recommend_careers
from app.core.security import require_api_key

router = APIRouter()


@router.post("/career-recommendations", response_model=CareerRecommendationResponse, dependencies=[Depends(require_api_key)])
def career_recommendations(payload: CareerRecommendationRequest) -> CareerRecommendationResponse:
    return recommend_careers(payload)
