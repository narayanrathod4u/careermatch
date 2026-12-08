import re

from app.ml_models.job_matching_model import text_similarity
from app.schemas.candidate import CandidateProfile
from app.schemas.job import JobMatch, JobMatchRequest, JobMatchResponse, JobProfile


def normalize(value: str) -> str:
    return re.sub(r"[^a-z0-9+#]+", " ", value.lower()).strip()


def normalize_skills(skills: list[str]) -> set[str]:
    return {normalize(skill) for skill in skills if normalize(skill)}


def location_matches(candidate: CandidateProfile, job: JobProfile) -> bool:
    if not candidate.location and not candidate.preferred_locations:
        return True
    job_location = normalize(job.location)
    workplace = normalize(job.workplace)
    if workplace in {"remote", "work from home"}:
        return True
    candidates = [normalize(candidate.location or "")]
    candidates.extend(normalize(location) for location in candidate.preferred_locations)
    return any(location and (location in job_location or job_location in location) for location in candidates)


def calculate_match(candidate: CandidateProfile, job: JobProfile) -> JobMatch:
    candidate_skills = normalize_skills(candidate.skills)
    job_skill_names = {normalize(skill): skill for skill in job.skills if normalize(skill)}
    job_skills = set(job_skill_names)
    matched_normalized = sorted(candidate_skills & job_skills)
    missing_normalized = sorted(job_skills - candidate_skills)
    matched = [job_skill_names[skill] for skill in matched_normalized]
    missing = [job_skill_names[skill] for skill in missing_normalized]
    skill_score = len(matched) / len(job_skills) if job_skills else 0.0

    candidate_text = " ".join([
        *candidate.preferred_job_titles,
        *candidate.education,
        *candidate.skills,
    ])
    job_text = " ".join([job.title, job.category, job.description, *job.skills])
    title_text_score = text_similarity(candidate_text, job_text)

    location_score = 1.0 if location_matches(candidate, job) else 0.0
    employment_score = 1.0
    if candidate.employment_types:
        employment_score = 1.0 if normalize(job.employment_type) in {
            normalize(value) for value in candidate.employment_types
        } else 0.0

    compatibility = round(
        100 * (0.55 * skill_score + 0.25 * title_text_score + 0.10 * location_score + 0.10 * employment_score)
    )

    matched_display = [skill for skill in matched]
    missing_display = [skill for skill in missing]
    explanations: list[str] = []
    if matched_display:
        explanations.append(f"Matches {len(matched_display)} required skill(s): {', '.join(matched_display[:5])}.")
    if missing_display:
        explanations.append(f"Skills to develop: {', '.join(missing_display[:5])}.")
    if location_score:
        explanations.append("Location or workplace preference is compatible.")
    else:
        explanations.append("Location is outside the stated preferred locations.")

    return JobMatch(
        id=job.id,
        title=job.title,
        company=job.company,
        location=job.location,
        workplace=job.workplace,
        employment_type=job.employment_type,
        salary=job.salary,
        compatibility_score=max(0, min(100, compatibility)),
        matched_skills=matched_display,
        missing_skills=missing_display,
        explanation=explanations,
    )


def match_jobs(payload: JobMatchRequest) -> JobMatchResponse:
    recommendations = [calculate_match(payload.candidate, job) for job in payload.jobs]
    recommendations.sort(key=lambda item: item.compatibility_score, reverse=True)
    return JobMatchResponse(
        candidate_id=payload.candidate.candidate_id,
        recommendations=recommendations[:payload.limit],
    )
