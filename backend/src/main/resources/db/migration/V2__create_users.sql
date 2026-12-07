CREATE TABLE users (
    id            UUID PRIMARY KEY,
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Emails are stored in lower case, so a plain unique index is enough.
CREATE UNIQUE INDEX users_email_key ON users (email);
