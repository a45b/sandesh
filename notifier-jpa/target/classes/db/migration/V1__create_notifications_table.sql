-- Flyway migration: V1 – create notifications table
-- Requirements: 5.1, 5.2, 5.6, 5.7

CREATE TABLE notifications (
    id          VARCHAR(36)                  NOT NULL,
    recipient   VARCHAR(512)                 NOT NULL,
    subject     VARCHAR(1024)                NOT NULL,
    body        TEXT                         NOT NULL,
    channel     VARCHAR(64)                  NOT NULL,
    status      VARCHAR(64)                  NOT NULL
                    CHECK (status IN ('PENDING','SENT','FAILED')),
    created_at  TIMESTAMP WITH TIME ZONE     NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE     NOT NULL,
    CONSTRAINT pk_notifications PRIMARY KEY (id)
);

-- Req 5.6: index on recipient for efficient recipient-based queries
CREATE INDEX idx_notifications_recipient  ON notifications (recipient);

-- Req 5.7: index on created_at for efficient time-range queries
CREATE INDEX idx_notifications_created_at ON notifications (created_at);
