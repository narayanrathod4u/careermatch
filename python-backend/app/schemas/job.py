from pydantic import BaseModel, ConfigDict, Field

from app.schemas.candidate import CandidateProfile


class JobProfile(BaseModel):
    model_config = ConfigDict(extra="forbid")

    id: str = Field(max_length=80)
    title: str = Field(max_length=180)
    company: str = Field(default="", max_length=120)
    location: str = Field(default="", max_length=180)
    workplace: str = Field(default="", max_length=20)
    category: str = Field(default="", max_length=60)
    experience: str = Field(default="", max_length=40)
    employment_type: str = Field(default="", max_length=30)
    salary: str = Field(default="", max_length=40)
    skills: list[str] = Field(default_factory=list, max_length=500)
    description: str = Field(default="", max_length=5000)


class JobMatchRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    candidate: CandidateProfile
    jobs: list[JobProfile] = Field(min_length=1, max_length=500)
    limit: int = Field(default=10, ge=1, le=50)


class JobMatch(BaseModel):
    id: str
    title: str
    company: str
    location: str
    workplace: str
    employment_type: str
    salary: str
    compatibility_score: int = Field(ge=0, le=100)
    matched_skills: list[str]
    missing_skills: list[str]
    explanation: list[str]


class JobMatchResponse(BaseModel):
    candidate_id: str | None
    recommendations: list[JobMatch]
