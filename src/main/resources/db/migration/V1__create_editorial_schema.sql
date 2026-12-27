CREATE TABLE topic_proposals (
    id UUID PRIMARY KEY,
    topic TEXT NOT NULL,
    rationale TEXT NOT NULL,
    angle TEXT NOT NULL,
    proposed_sources JSONB NOT NULL DEFAULT '[]'::jsonb,
    status VARCHAR(16) NOT NULL
        CHECK (status IN ('PROPOSED', 'SELECTED', 'REJECTED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_topic_proposals_sources_array
        CHECK (jsonb_typeof(proposed_sources) = 'array')
);

CREATE TABLE article_projects (
    id UUID PRIMARY KEY,
    topic_proposal_id UUID NOT NULL UNIQUE
        REFERENCES topic_proposals (id),
    status VARCHAR(32) NOT NULL
        CHECK (status IN (
            'TOPIC_SELECTED',
            'DRAFT_READY',
            'IN_REVIEW',
            'AWAITING_HUMAN_REVIEW',
            'CHANGES_REQUESTED',
            'APPROVED',
            'REJECTED'
        )),
    current_draft_version_id UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE draft_versions (
    id UUID PRIMARY KEY,
    article_project_id UUID NOT NULL
        REFERENCES article_projects (id),
    version_number INTEGER NOT NULL CHECK (version_number > 0),
    content_markdown TEXT NOT NULL,
    creator_type VARCHAR(8) NOT NULL
        CHECK (creator_type IN ('HUMAN', 'AGENT')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_draft_versions_project_number
        UNIQUE (article_project_id, version_number),
    CONSTRAINT uq_draft_versions_id_project
        UNIQUE (id, article_project_id)
);

ALTER TABLE article_projects
    ADD CONSTRAINT fk_article_projects_current_draft_version
        FOREIGN KEY (current_draft_version_id, id)
        REFERENCES draft_versions (id, article_project_id);

CREATE TABLE review_runs (
    id UUID PRIMARY KEY,
    article_project_id UUID NOT NULL
        REFERENCES article_projects (id),
    draft_version_id UUID NOT NULL,
    review_type VARCHAR(16) NOT NULL
        CHECK (review_type IN ('EDITORIAL', 'FACT_CHECK')),
    status VARCHAR(24) NOT NULL,
    report JSONB,
    simulated BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_review_runs_draft_version
        FOREIGN KEY (draft_version_id, article_project_id)
        REFERENCES draft_versions (id, article_project_id),
    CONSTRAINT ck_review_runs_report_object
        CHECK (report IS NULL OR jsonb_typeof(report) = 'object')
);

CREATE TABLE workflow_events (
    id UUID PRIMARY KEY,
    topic_proposal_id UUID REFERENCES topic_proposals (id),
    article_project_id UUID REFERENCES article_projects (id),
    draft_version_id UUID REFERENCES draft_versions (id),
    actor_name VARCHAR(128) NOT NULL,
    action VARCHAR(64) NOT NULL,
    comment TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_workflow_events_has_subject
        CHECK (topic_proposal_id IS NOT NULL OR article_project_id IS NOT NULL)
);

CREATE INDEX ix_topic_proposals_status_created_at
    ON topic_proposals (status, created_at);

CREATE INDEX ix_article_projects_status_updated_at
    ON article_projects (status, updated_at);

CREATE INDEX ix_draft_versions_project_number
    ON draft_versions (article_project_id, version_number);

CREATE INDEX ix_review_runs_project_version_type
    ON review_runs (article_project_id, draft_version_id, review_type);

CREATE INDEX ix_workflow_events_project_created_at
    ON workflow_events (article_project_id, created_at);

CREATE INDEX ix_workflow_events_topic_created_at
    ON workflow_events (topic_proposal_id, created_at);
