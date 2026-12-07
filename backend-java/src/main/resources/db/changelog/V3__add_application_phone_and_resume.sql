ALTER TABLE job_applications ADD COLUMN phone VARCHAR(30) DEFAULT '' NOT NULL;
ALTER TABLE job_applications ADD COLUMN resume_pdf BLOB;
