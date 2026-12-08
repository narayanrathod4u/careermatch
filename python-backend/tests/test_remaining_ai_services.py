from fastapi.testclient import TestClient

from app.main import app
from app.schemas.prediction import (
    CareerRecommendationRequest,
    SalaryPredictionRequest,
    SkillGapRequest,
)
from app.services.career_service import recommend_careers
from app.services.salary_service import predict_salary
from app.services.skill_gap_service import analyze_skill_gap

client = TestClient(app)


def test_skill_gap_service_returns_missing_skills_and_roadmap():
    response = analyze_skill_gap(SkillGapRequest(
        candidate_skills=["Python", "SQL"],
        required_skills=["Python", "SQL", "Docker", "Kubernetes"],
        target_role="Cloud Engineer",
    ))

    assert "docker" in response.missing_skills
    assert "kubernetes" in response.missing_skills
    assert response.learning_roadmap


def test_salary_prediction_returns_no_estimate_without_matching_sample():
    response = predict_salary(SalaryPredictionRequest(
        job_title="Rare New Role",
        country="Unknown Country",
        experience_years=5,
    ))

    assert response.estimated_low is None
    assert response.estimated_high is None
    assert response.confidence == "insufficient_data"
    assert "not verified" in response.data_source


def test_salary_prediction_uses_visible_sample_dataset():
    response = predict_salary(SalaryPredictionRequest(
        job_title="Python Developer",
        country="India",
        experience_years=3,
    ))

    assert response.estimated_low is not None
    assert response.estimated_high is not None
    assert response.currency == "INR"
    assert response.confidence == "sample_only"


def test_career_recommendations_rank_and_explain():
    response = recommend_careers(CareerRecommendationRequest(
        current_role="Software Developer",
        skills=["Python", "SQL", "Machine Learning"],
        education=["Computer Science"],
        interests=["Artificial Intelligence"],
    ))

    assert response.recommendations
    assert 0 <= response.recommendations[0].score <= 100
    assert response.recommendations[0].reason


def test_skill_gap_endpoint_is_routed():
    response = client.post(
        "/api/ai/skill-gap",
        json={
            "candidate_skills": ["Python"],
            "required_skills": ["Python", "Docker"],
            "target_role": "Python Developer",
        },
    )
    assert response.status_code == 200


def test_salary_endpoint_rejects_empty_job_title():
    response = client.post(
        "/api/ai/salary-prediction",
        json={"job_title": "", "country": "India"},
    )
    assert response.status_code == 422


def test_career_endpoint_is_routed():
    response = client.post(
        "/api/ai/career-recommendations",
        json={
            "current_role": "Developer",
            "skills": ["Python", "SQL"],
            "experience_years": 2,
        },
    )
    assert response.status_code == 200
