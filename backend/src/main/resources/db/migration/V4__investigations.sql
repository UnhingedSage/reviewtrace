CREATE TABLE investigations (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), workspace_id UUID NOT NULL,
 transaction_id UUID NOT NULL, title VARCHAR(160) NOT NULL, description TEXT NOT NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'OPEN' CHECK(status IN ('OPEN','ASSIGNED','IN_REVIEW','RESOLVED','CLOSED')),
 priority VARCHAR(10) NOT NULL CHECK(priority IN ('LOW','MEDIUM','HIGH','CRITICAL')),
 assigned_to UUID, created_by UUID NOT NULL, resolution VARCHAR(24), resolution_notes TEXT,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), resolved_at TIMESTAMPTZ,
 version BIGINT NOT NULL DEFAULT 0, UNIQUE(workspace_id,id), UNIQUE(workspace_id,transaction_id),
 FOREIGN KEY(workspace_id,transaction_id) REFERENCES transactions(workspace_id,id),
 FOREIGN KEY(workspace_id,assigned_to) REFERENCES workspace_members(workspace_id,user_id),
 FOREIGN KEY(workspace_id,created_by) REFERENCES workspace_members(workspace_id,user_id),
 CHECK(status='OPEN' OR assigned_to IS NOT NULL),
 CHECK((status IN ('RESOLVED','CLOSED')) = (resolution IS NOT NULL AND resolution_notes IS NOT NULL AND resolved_at IS NOT NULL)),
 CHECK(resolution IS NULL OR resolution IN ('FALSE_POSITIVE','EXPECTED_ACTIVITY','POLICY_VIOLATION','ESCALATED','INCONCLUSIVE'))
);
CREATE INDEX investigations_filter_idx ON investigations(workspace_id,status,priority,updated_at DESC,id);
CREATE INDEX investigations_assignee_idx ON investigations(workspace_id,assigned_to);
CREATE TABLE investigation_comments (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), workspace_id UUID NOT NULL, investigation_id UUID NOT NULL,
 author_id UUID NOT NULL, content TEXT NOT NULL CHECK(length(content) BETWEEN 1 AND 4000), created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 FOREIGN KEY(workspace_id,investigation_id) REFERENCES investigations(workspace_id,id),
 FOREIGN KEY(workspace_id,author_id) REFERENCES workspace_members(workspace_id,user_id)
);
CREATE INDEX investigation_comments_idx ON investigation_comments(workspace_id,investigation_id,created_at,id);
CREATE TABLE investigation_events (
 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, workspace_id UUID NOT NULL, investigation_id UUID NOT NULL,
 actor_id UUID NOT NULL, action VARCHAR(30) NOT NULL, previous_state JSONB, new_state JSONB NOT NULL,
 reason TEXT, occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 FOREIGN KEY(workspace_id,investigation_id) REFERENCES investigations(workspace_id,id),
 FOREIGN KEY(workspace_id,actor_id) REFERENCES workspace_members(workspace_id,user_id)
);
CREATE INDEX investigation_events_idx ON investigation_events(workspace_id,investigation_id,id);
