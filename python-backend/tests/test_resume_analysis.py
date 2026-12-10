from fastapi.testclient import TestClient

from app.main import app
from app.services.resume_service import analyze_resume_text

client = TestClient(app)


def test_resume_text_analysis_extracts_structured_fields():
    text = """
    Narayan Rathod
    narayan@example.com
    +91 98765 43210
    Summary
    Python and FastAPI developer with SQL and Docker experience.
    Education
    Bachelor of Engineering in Computer Science
    Experience
    Software Developer at Example Tech
    Projects
    CareerMatch Job Matching Platform
    Certifications
    AWS Certified Cloud Practitioner
    """

    result = analyze_resume_text("resume.txt", text)

    assert result.email == "narayan@example.com"
    assert result.phone is not None
    assert "Python" in [skill.title() for skill in result.technical_skills]
    assert "Bachelor of Engineering" in " ".join(result.education)
    assert "Software Developer" in " ".join(result.experience)
    assert "CareerMatch" in " ".join(result.projects)


def test_resume_endpoint_rejects_non_resume_file():
    response = client.post(
        "/api/ai/analyze-resume",
        files={"file": ("notes.txt", b"not a resume", "text/plain")},
    )
    assert response.status_code == 400


def test_resume_endpoint_rejects_malformed_pdf():
    response = client.post(
        "/api/ai/analyze-resume",
        files={"file": ("resume.pdf", b"%PDF-not-a-real-pdf", "application/pdf")},
    )
    assert response.status_code == 400
    assert "could not be parsed" in response.json()["detail"].lower()
