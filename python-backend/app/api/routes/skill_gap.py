from fastapi import APIRouter, Depends

from app.schemas.prediction import SkillGapRequest, SkillGapResponse
from app.services.skill_gap_service import analyze_skill_gap
from app.core.security import require_api_key

router = APIRouter()


@router.post("/skill-gap", response_model=SkillGapResponse, dependencies=[Depends(require_api_key)])
def get_skill_gap(payload: SkillGapRequest) -> SkillGapResponse:
    return analyze_skill_gap(payload)
