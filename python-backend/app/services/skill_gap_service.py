from app.schemas.prediction import LearningResource, SkillGapRequest, SkillGapResponse


SKILL_RESOURCES = {
    "python": ("Python for Everybody", "Beginner"),
    "java": ("Java Programming and Software Engineering", "Beginner"),
    "javascript": ("JavaScript Algorithms and Data Structures", "Beginner"),
    "typescript": ("TypeScript Essential Training", "Intermediate"),
    "react": ("Meta React Basics", "Intermediate"),
    "node.js": ("Node.js Application Development", "Intermediate"),
    "sql": ("SQL for Data Science", "Beginner"),
    "mysql": ("MySQL Database Administration", "Intermediate"),
    "mongodb": ("MongoDB Associate Certification", "Intermediate"),
    "docker": ("Docker and Kubernetes training", "Intermediate"),
    "kubernetes": ("Certified Kubernetes Application Developer", "Intermediate"),
    "aws": ("AWS Certified Solutions Architect", "Intermediate"),
    "azure": ("Microsoft Certified: Azure Administrator", "Intermediate"),
    "google cloud": ("Google Cloud Associate Cloud Engineer", "Intermediate"),
    "cybersecurity": ("CompTIA Security+", "Intermediate"),
    "machine learning": ("Machine Learning Specialization", "Intermediate"),
    "artificial intelligence": ("AI for Everyone", "Beginner"),
    "tensorflow": ("TensorFlow Developer Certificate", "Advanced"),
    "pytorch": ("PyTorch for Deep Learning", "Intermediate"),
    "git": ("Git Version Control training", "Beginner"),
    "spring boot": ("Spring Framework and Spring Boot course", "Intermediate"),
    "fastapi": ("Building APIs with FastAPI", "Intermediate"),
}


def normalize_skill(skill: str) -> str:
    return " ".join(skill.lower().strip().replace(".", "", 1).replace("-", " ").split())


def analyze_skill_gap(payload: SkillGapRequest) -> SkillGapResponse:
    existing = {normalize_skill(skill) for skill in payload.candidate_skills if skill.strip()}
    required = {normalize_skill(skill) for skill in payload.required_skills if skill.strip()}
    missing = sorted(required - existing)

    learning = []
    for skill in missing:
        resource, level = SKILL_RESOURCES.get(
            skill,
            (f"{skill.title()} fundamentals course or an applicable professional certification", "Beginner"),
        )
        learning.append(LearningResource(skill=skill, course_or_certification=resource, level=level))

    roadmap = []
    if missing:
        roadmap.append("Week 1-2: Review fundamentals and complete foundational exercises.")
        roadmap.extend(
            f"Week {index + 3}-{index + 5}: Practice {item.skill} through a focused project "
            f"using {item.course_or_certification}."
            for index, item in enumerate(learning[:5])
        )
        roadmap.append("Final week: Build or update a portfolio project that demonstrates the missing skills.")
    else:
        roadmap.append("Maintain expertise with an advanced project and relevant professional certification.")

    return SkillGapResponse(
        target_role=payload.target_role,
        existing_skills=sorted(existing),
        missing_skills=missing,
        recommended_learning=learning,
        learning_roadmap=roadmap,
    )
