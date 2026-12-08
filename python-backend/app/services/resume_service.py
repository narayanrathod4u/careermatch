from app.schemas.resume import ResumeAnalysisResponse
from app.utils.text_processing import (
    clean_text,
    extract_candidate_name,
    extract_email,
    extract_phone,
    extract_section,
    extract_skills,
)


def analyze_resume_text(file_name: str, raw_text: str) -> ResumeAnalysisResponse:
    text = clean_text(raw_text)
    technical_skills, non_technical_skills = extract_skills(text)

    experience = extract_section(text, ("experience", "work experience", "employment"))
    education = extract_section(text, ("education",))
    certifications = extract_section(text, ("certifications", "certification"))
    projects = extract_section(text, ("projects", "project"))

    return ResumeAnalysisResponse(
        file_name=file_name,
        text_length=len(text),
        candidate_name=extract_candidate_name(text),
        email=extract_email(text),
        phone=extract_phone(text),
        technical_skills=technical_skills,
        non_technical_skills=non_technical_skills,
        education=education,
        experience=experience,
        certifications=certifications,
        projects=projects,
    )
