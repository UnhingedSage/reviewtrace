CREATE TABLE import_batches (
 id UUID PRIMARY KEY, workspace_id UUID NOT NULL REFERENCES workspaces(id),
 imported_by UUID NOT NULL REFERENCES users(id), filename VARCHAR(255) NOT NULL,
 total_rows INTEGER NOT NULL DEFAULT 0, accepted_rows INTEGER NOT NULL DEFAULT 0,
 rejected_rows INTEGER NOT NULL DEFAULT 0, duplicate_rows INTEGER NOT NULL DEFAULT 0,
 imported_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(workspace_id,id),
 CHECK(total_rows=accepted_rows+rejected_rows+duplicate_rows)
);
CREATE TABLE transactions (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(), workspace_id UUID NOT NULL REFERENCES workspaces(id),
 import_batch_id UUID NOT NULL, external_id VARCHAR(120) NOT NULL, account_reference VARCHAR(120) NOT NULL,
 amount NUMERIC(19,4) NOT NULL CHECK(amount>0), currency CHAR(3) NOT NULL,
 transaction_type VARCHAR(30) NOT NULL, merchant VARCHAR(200) NOT NULL, country CHAR(2) NOT NULL,
 occurred_at TIMESTAMPTZ NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 UNIQUE(workspace_id,external_id), FOREIGN KEY(workspace_id,import_batch_id) REFERENCES import_batches(workspace_id,id)
);
CREATE INDEX transactions_workspace_time_idx ON transactions(workspace_id,occurred_at DESC,id);
CREATE INDEX transactions_workspace_account_idx ON transactions(workspace_id,account_reference);
CREATE TABLE import_errors (
 batch_id UUID NOT NULL REFERENCES import_batches(id), record_number BIGINT NOT NULL,
 reason VARCHAR(250) NOT NULL, PRIMARY KEY(batch_id,record_number)
);
CREATE INDEX import_batches_workspace_idx ON import_batches(workspace_id,imported_at DESC,id);
