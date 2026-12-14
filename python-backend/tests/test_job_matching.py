from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_match_jobs_ranks_best_skill_match_first():
    response = client.post(
        "/api/ai/match-jobs",
        json={
            "candidate": {
                "candidate_id": "candidate-1",
                "skills": ["Python", "FastAPI", "SQL"],
                "education": ["Computer Science"],
                "experience_years": 3,
                "location": "Pune",
                "preferred_locations": ["Pune", "Remote"],
                "preferred_job_titles": ["Python Developer"],
                "employment_types": ["Full-Time"],
            },
            "jobs": [
                {
                    "id": "job-1",
                    "title": "Python Developer",
                    "company": "Example Tech",
                    "location": "Pune",
                    "workplace": "Hybrid",
                    "employment_type": "Full-Time",
                    "salary": "Competitive",
                    "skills": ["Python", "FastAPI", "SQL"],
                    "description": "Build Python APIs and database integrations.",
                },
                {
                    "id": "job-2",
                    "title": "Java Developer",
                    "company": "Other Tech",
                    "location": "Mumbai",
                    "workplace": "On-Site",
                    "employment_type": "Full-Time",
                    "salary": "Competitive",
                    "skills": ["Java", "Spring Boot"],
                    "description": "Build Java Spring applications.",
                },
            ],
            "limit": 2,
        },
    )

    assert response.status_code == 200
    body = response.json()
    assert body["candidate_id"] == "candidate-1"
    assert body["recommendations"][0]["id"] == "job-1"
    assert body["recommendations"][0]["compatibility_score"] > body["recommendations"][1]["compatibility_score"]
    assert "Python" in body["recommendations"][0]["matched_skills"]
    assert body["recommendations"][0]["missing_skills"] == []
    assert "Java" in body["recommendations"][1]["missing_skills"]


def test_match_jobs_supports_search_title_without_candidate_skills():
    response = client.post(
        "/api/ai/match-jobs",
        json={
            "candidate": {"preferred_job_titles": ["Product Designer"]},
            "jobs": [
                {
                    "id": "job-1",
                    "title": "Product Designer",
                    "description": "Design digital product experiences.",
                },
                {
                    "id": "job-2",
                    "title": "Warehouse Associate",
                    "description": "Prepare and ship customer orders.",
                },
            ],
            "limit": 2,
        },
    )

    assert response.status_code == 200
    body = response.json()
    assert body["recommendations"][0]["id"] == "job-1"
    assert body["recommendations"][0]["compatibility_score"] > body["recommendations"][1]["compatibility_score"]


def test_match_jobs_rejects_empty_job_list():
    response = client.post(
        "/api/ai/match-jobs",
        json={"candidate": {"skills": ["Python"]}, "jobs": []},
    )
    assert response.status_code == 422
