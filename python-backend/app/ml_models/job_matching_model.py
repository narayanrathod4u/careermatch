from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity


def text_similarity(candidate_text: str, job_text: str) -> float:
    """Return a bounded TF-IDF cosine similarity for short profile text."""
    if not candidate_text.strip() or not job_text.strip():
        return 0.0

    vectorizer = TfidfVectorizer(lowercase=True, stop_words="english", ngram_range=(1, 2))
    matrix = vectorizer.fit_transform([candidate_text, job_text])
    score = float(cosine_similarity(matrix[0], matrix[1])[0][0])
    return max(0.0, min(1.0, score))
