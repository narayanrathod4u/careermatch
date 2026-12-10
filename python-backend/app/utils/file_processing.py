from io import BytesIO

from docx import Document
from fastapi import HTTPException, UploadFile
from pypdf import PdfReader

MAX_UPLOAD_BYTES = 10 * 1024 * 1024


def validate_resume_upload(upload: UploadFile) -> bytes:
    filename = (upload.filename or "").strip()
    if "." not in filename:
        raise HTTPException(status_code=400, detail="Resume must be a PDF or DOCX file.")

    suffix = filename.lower().rsplit(".", 1)[-1]
    if suffix not in {"pdf", "docx"}:
        raise HTTPException(status_code=400, detail="Only PDF and DOCX resume uploads are supported.")

    content = upload.file.read(MAX_UPLOAD_BYTES + 1)
    if not content:
        raise HTTPException(status_code=400, detail="The uploaded resume is empty.")
    if len(content) > MAX_UPLOAD_BYTES:
        raise HTTPException(status_code=413, detail="Resume upload exceeds the 10 MB limit.")

    if suffix == "pdf":
        if not content.startswith(b"%PDF-"):
            raise HTTPException(status_code=400, detail="The uploaded PDF file is invalid.")
    else:
        if not content.startswith(b"PK\x03\x04"):
            raise HTTPException(status_code=400, detail="The uploaded DOCX file is invalid.")

    return content


def extract_text_from_resume(filename: str, content: bytes) -> str:
    suffix = filename.lower().rsplit(".", 1)[-1]
    try:
        if suffix == "pdf":
            reader = PdfReader(BytesIO(content))
            return "\n".join(page.extract_text() or "" for page in reader.pages)

        document = Document(BytesIO(content))
        paragraphs = [paragraph.text for paragraph in document.paragraphs]
        for table in document.tables:
            for row in table.rows:
                paragraphs.append(" ".join(cell.text for cell in row.cells))
        return "\n".join(paragraphs)
    except Exception as error:
        raise HTTPException(
            status_code=400,
            detail="The resume file could not be parsed. Upload a valid PDF or DOCX file.",
        ) from error
