import re
from collections import OrderedDict


TECHNICAL_SKILLS = {
    "python", "java", "javascript", "typescript", "c", "c++", "c#", ".net", "php",
    "html", "css", "react", "angular", "vue", "node.js", "django", "flask",
    "spring boot", "fastapi", "sql", "mysql", "postgresql", "mongodb", "redis",
    "aws", "azure", "google cloud", "docker", "kubernetes", "terraform",
    "git", "github", "linux", "cybersecurity", "data analysis", "machine learning",
    "artificial intelligence", "pandas", "numpy", "scikit-learn", "tensorflow",
    "pytorch", "excel", "power bi", "tableau", "selenium",
}

NON_TECHNICAL_SKILLS = {
    "communication", "leadership", "teamwork", "problem solving", "critical thinking",
    "time management", "project management", "adaptability", "creativity",
    "decision making", "presentation", "research", "analytical thinking",
}


def clean_text(text: str) -> str:
    text = text.replace("\x00", " ")
    text = re.sub(r"[ \t]+", " ", text)
    text = re.sub(r"\n{3,}", "\n\n", text)
    return text.strip()


def unique_preserving_order(values: list[str]) -> list[str]:
    return list(OrderedDict((value.lower(), value) for value in values).values())


def extract_email(text: str) -> str | None:
    match = re.search(r"\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}\b", text, re.I)
    return match.group(0) if match else None


def extract_phone(text: str) -> str | None:
    patterns = (
        r"\+\d{1,3}[\s.-]?\(?\d{2,4}\)?(?:[\s.-]?\d){7,12}",
        r"\b(?:\(?\d{2,4}\)?[\s.-]?)?(?:\d{3,5}[\s.-]?){2}\d{3,5}\b",
        r"\b\d{10,15}\b",
    )
    for pattern in patterns:
        match = re.search(pattern, text)
        if match:
            digits = re.sub(r"\D", "", match.group(0))
            if 7 <= len(digits) <= 15:
                return match.group(0).strip()
    return None


def extract_candidate_name(text: str) -> str | None:
    for line in text.splitlines():
        line = line.strip()
        if not line or "@" in line or re.search(r"(resume|curriculum vitae|cv)", line, re.I):
            continue
        words = re.findall(r"[A-Za-z][A-Za-z'-]*", line)
        if 2 <= len(words) <= 5:
            return " ".join(words)
    return None


def extract_skills(text: str) -> tuple[list[str], list[str]]:
    lowered = " " + clean_text(text).lower() + " "
    technical = []
    non_technical = []
    for skill in sorted(TECHNICAL_SKILLS, key=len, reverse=True):
        pattern = rf"(?<![a-z0-9]){re.escape(skill)}(?![a-z0-9])"
        if re.search(pattern, lowered):
            technical.append(skill)
    for skill in sorted(NON_TECHNICAL_SKILLS, key=len, reverse=True):
        pattern = rf"(?<![a-z0-9]){re.escape(skill)}(?![a-z0-9])"
        if re.search(pattern, lowered):
            non_technical.append(skill)
    return unique_preserving_order(technical), unique_preserving_order(non_technical)


def extract_section(text: str, headings: tuple[str, ...]) -> list[str]:
    lines = text.splitlines()
    found: list[str] = []
    in_section = False
    heading_pattern = re.compile(
        r"^\s*(?:about|summary|objective|career)??\s*(" + "|".join(re.escape(h) for h in headings) + r")\s*:?\s*$",
        re.I,
    )
    known_headings = re.compile(
        r"^\s*(education|experience|work experience|employment|projects?|certifications?|"
        r"skills|technical skills|contact|summary|objective)\s*:?\s*$",
        re.I,
    )

    for line in lines:
        stripped = line.strip()
        if heading_pattern.match(stripped):
            in_section = True
            continue
        if in_section and known_headings.match(stripped):
            break
        if in_section and stripped:
            found.append(stripped)
    return unique_preserving_order(found)[:20]
