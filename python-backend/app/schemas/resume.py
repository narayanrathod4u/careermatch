from pydantic import BaseModel, Field


class ResumeAnalysisResponse(BaseModel):
    file_name: str = Field(max_length=255)
    text_length: int = Field(ge=0)
    candidate_name: str | None = None
    email: str | None = None
    phone: str | None = None
    technical_skills: list[str] = Field(default_factory=list)
    non_technical_skills: list[str] = Field(default_factory=list)
    education: list[str] = Field(default_factory=list)
    experience: list[str] = Field(default_factory=list)
    certifications: list[str] = Field(default_factory=list)
    projects: list[str] = Field(default_factory=list)
