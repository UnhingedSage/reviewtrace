ALTER TABLE transactions ADD UNIQUE(workspace_id,id);
CREATE TABLE findings (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), workspace_id UUID NOT NULL,
 transaction_id UUID NOT NULL, detection_type VARCHAR(40) NOT NULL,
 severity VARCHAR(10) NOT NULL CHECK(severity IN ('LOW','MEDIUM','HIGH')),
 score INTEGER NOT NULL CHECK(score BETWEEN 0 AND 100), explanation TEXT NOT NULL,
 rule_version VARCHAR(20) NOT NULL, detected_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 FOREIGN KEY(workspace_id,transaction_id) REFERENCES transactions(workspace_id,id),
 UNIQUE(workspace_id,transaction_id,detection_type,rule_version)
);
CREATE INDEX findings_workspace_idx ON findings(workspace_id,score DESC,id);
