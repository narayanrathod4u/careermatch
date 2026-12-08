from pydantic import BaseModel, ConfigDict, Field


class SkillGapRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    candidate_skills: list[str] = Field(default_factory=list, max_length=500)
    required_skills: list[str] = Field(default_factory=list, max_length=500)
    target_role: str = Field(default="", max_length=180)


class LearningResource(BaseModel):
    skill: str
    course_or_certification: str
    level: str


class SkillGapResponse(BaseModel):
    target_role: str
    existing_skills: list[str]
    missing_skills: list[str]
    recommended_learning: list[LearningResource]
    learning_roadmap: list[str]


class SalaryPredictionRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    job_title: str = Field(min_length=1, max_length=180)
    country: str = Field(min_length=1, max_length=100)
    experience_years: float = Field(default=0, ge=0, le=80)
    skills: list[str] = Field(default_factory=list, max_length=500)
    currency: str | None = Field(default=None, max_length=10)


class SalaryPredictionResponse(BaseModel):
    job_title: str
    country: str
    currency: str
    estimated_low: float | None
    estimated_high: float | None
    estimate_basis: str
    data_source: str
    confidence: str


class CareerRecommendationRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    current_role: str = Field(default="", max_length=180)
    skills: list[str] = Field(default_factory=list, max_length=500)
    education: list[str] = Field(default_factory=list, max_length=100)
    experience_years: float = Field(default=0, ge=0, le=80)
    interests: list[str] = Field(default_factory=list, max_length=100)


class CareerRecommendation(BaseModel):
    role: str
    score: int = Field(ge=0, le=100)
    reason: str
    required_skills: list[str]
    development_opportunities: list[str]


class CareerRecommendationResponse(BaseModel):
    current_role: str
    recommendations: list[CareerRecommendation]
