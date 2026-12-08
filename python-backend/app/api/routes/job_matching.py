from fastapi import APIRouter, Depends

from app.schemas.job import JobMatchRequest, JobMatchResponse
from app.services.matching_service import match_jobs
from app.core.security import require_api_key

router = APIRouter()


@router.post("/match-jobs", response_model=JobMatchResponse, dependencies=[Depends(require_api_key)])
def recommend_jobs(payload: JobMatchRequest) -> JobMatchResponse:
    return match_jobs(payload)
