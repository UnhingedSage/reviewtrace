CREATE TABLE users (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
 email VARCHAR(254) NOT NULL UNIQUE CHECK (email = lower(email)),
 password_hash VARCHAR(255) NOT NULL,
 display_name VARCHAR(120) NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 active BOOLEAN NOT NULL DEFAULT true
);
CREATE TABLE workspaces (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
 name VARCHAR(120) NOT NULL,
 description TEXT,
 created_by UUID NOT NULL REFERENCES users(id),
 created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE workspace_members (
 workspace_id UUID NOT NULL REFERENCES workspaces(id),
 user_id UUID NOT NULL REFERENCES users(id),
 role VARCHAR(16) NOT NULL CHECK (role IN ('ADMIN','REVIEWER','VIEWER')),
 joined_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 PRIMARY KEY (workspace_id,user_id)
);
CREATE INDEX workspace_members_user_idx ON workspace_members(user_id);
