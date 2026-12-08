from fastapi import Header, HTTPException

from app.core.config import settings


def require_api_key(x_api_key: str | None = Header(default=None)) -> None:
    """Require an API key only when AI_API_KEY is explicitly configured."""
    if not settings.ai_api_key:
        return
    if x_api_key != settings.ai_api_key:
        raise HTTPException(status_code=401, detail="Invalid or missing API key.")
