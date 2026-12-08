from pydantic import BaseModel, ConfigDict, Field


class CandidateProfile(BaseModel):
    model_config = ConfigDict(extra="forbid")

    candidate_id: str | None = Field(default=None, max_length=80)
    skills: list[str] = Field(default_factory=list, max_length=500)
    education: list[str] = Field(default_factory=list, max_length=100)
    experience_years: float = Field(default=0, ge=0, le=80)
    location: str | None = Field(default=None, max_length=180)
    preferred_locations: list[str] = Field(default_factory=list, max_length=50)
    preferred_job_titles: list[str] = Field(default_factory=list, max_length=100)
    employment_types: list[str] = Field(default_factory=list, max_length=50)
