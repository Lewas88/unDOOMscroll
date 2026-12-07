-- One NextDNS profile per user. The API key is stored encrypted (AES-256-GCM, base64 of IV + ciphertext).
CREATE TABLE dns_connections (
    user_id            UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    profile_id         VARCHAR(32) NOT NULL,
    encrypted_api_key  TEXT NOT NULL,
    connected_at       TIMESTAMP WITH TIME ZONE NOT NULL
);
