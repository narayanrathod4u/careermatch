from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.api.routes.health import router as health_router
from app.api.routes.job_matching import router as job_matching_router
from app.api.routes.resume_analysis import router as resume_analysis_router
from app.api.routes.skill_gap import router as skill_gap_router
from app.api.routes.salary_prediction import router as salary_prediction_router
from app.api.routes.career_recommendation import router as career_recommendation_router
from app.core.config import settings

app = FastAPI(
    title=settings.app_name,
    version="0.1.0",
    description="CareerMatch AI service foundation.",
)
if settings.cors_origins:
    app.add_middleware(
        CORSMiddleware,
        allow_origins=list(settings.cors_origins),
        allow_credentials=True,
        allow_methods=["GET", "POST"],
        allow_headers=["Content-Type", "X-API-Key"],
    )
app.include_router(health_router, prefix=settings.api_prefix, tags=["health"])
app.include_router(job_matching_router, prefix=settings.api_prefix, tags=["ai-matching"])
app.include_router(resume_analysis_router, prefix=settings.api_prefix, tags=["resume-analysis"])
app.include_router(skill_gap_router, prefix=settings.api_prefix, tags=["ai-career"])
app.include_router(salary_prediction_router, prefix=settings.api_prefix, tags=["ai-career"])
app.include_router(career_recommendation_router, prefix=settings.api_prefix, tags=["ai-career"])
