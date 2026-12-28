DROP INDEX ix_review_runs_project_version_type;

ALTER TABLE review_runs
    ADD CONSTRAINT uq_review_runs_project_version_type
        UNIQUE (article_project_id, draft_version_id, review_type);
