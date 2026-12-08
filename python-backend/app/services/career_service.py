from app.schemas.prediction import (
    CareerRecommendation,
    CareerRecommendationRequest,
    CareerRecommendationResponse,
)


CAREER_PROFILES = {
    "data scientist": {
        "skills": ["python", "sql", "machine learning", "pandas", "statistics"],
        "opportunities": ["MLOps", "research", "data leadership"],
    },
    "machine learning engineer": {
        "skills": ["python", "machine learning", "tensorflow", "pytorch", "docker", "aws"],
        "opportunities": ["AI platform engineering", "model deployment", "MLOps leadership"],
    },
    "cloud engineer": {
        "skills": ["aws", "azure", "linux", "docker", "kubernetes", "terraform"],
        "opportunities": ["cloud architecture", "platform engineering", "DevOps leadership"],
    },
    "cybersecurity analyst": {
        "skills": ["cybersecurity", "networking", "linux", "incident response", "threat analysis"],
        "opportunities": ["security architecture", "SOC leadership", "penetration testing"],
    },
    "full stack developer": {
        "skills": ["javascript", "typescript", "react", "node.js", "sql", "git"],
        "opportunities": ["technical leadership", "solution architecture", "developer advocacy"],
    },
    "software engineer": {
        "skills": ["programming", "data structures", "git", "testing", "problem solving"],
        "opportunities": ["technical leadership", "solution architecture", "engineering management"],
    },
}


def normalize(value: str) -> str:
    return " ".join(value.lower().strip().replace("-", " ").split())


def recommend_careers(payload: CareerRecommendationRequest) -> CareerRecommendationResponse:
    candidate_skills = {normalize(skill) for skill in payload.skills if skill.strip()}
    candidate_text = " ".join([payload.current_role, *payload.skills, *payload.education, *payload.interests]).lower()

    recommendations = []
    for role, profile in CAREER_PROFILES.items():
        required = set(profile["skills"])
        overlap = candidate_skills & required
        title_overlap = 30 if role in normalize(candidate_text) else 0
        interest_overlap = sum(
            12 for interest in payload.interests if normalize(interest) in role or role in normalize(interest)
        )
        score = min(100, round(15 + 12 * len(overlap) + title_overlap + interest_overlap))
        reason_parts = []
        if overlap:
            reason_parts.append(f"Matches {len(overlap)} relevant skill(s): {', '.join(sorted(overlap))}")
        if title_overlap:
            reason_parts.append("Aligns with the current or target role")
        if not reason_parts:
            reason_parts.append("Potential career path based on stated qualifications and interests")

        recommendations.append(CareerRecommendation(
            role=role.title(),
            score=score,
            reason="; ".join(reason_parts) + ".",
            required_skills=profile["skills"],
            development_opportunities=profile["opportunities"],
        ))

    recommendations.sort(key=lambda item: item.score, reverse=True)
    return CareerRecommendationResponse(
        current_role=payload.current_role,
        recommendations=recommendations[:5],
    )
