from fastapi import APIRouter, Depends, File, UploadFile

from app.schemas.resume import ResumeAnalysisResponse
from app.services.resume_service import analyze_resume_text
from app.utils.file_processing import extract_text_from_resume, validate_resume_upload
from app.core.security import require_api_key

router = APIRouter()


@router.post("/analyze-resume", response_model=ResumeAnalysisResponse, dependencies=[Depends(require_api_key)])
async def analyze_resume(file: UploadFile = File(...)) -> ResumeAnalysisResponse:
    filename = (file.filename or "resume").strip()
    content = validate_resume_upload(file)
    text = extract_text_from_resume(filename, content)
    return analyze_resume_text(filename, text)
