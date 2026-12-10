CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(64)  NOT NULL UNIQUE,
    color       VARCHAR(16)  NOT NULL,
    icon        VARCHAR(32)  NOT NULL
);

CREATE TABLE budgets (
    id            BIGSERIAL PRIMARY KEY,
    category_id   BIGINT       NOT NULL REFERENCES categories (id),
    month_key     VARCHAR(7)   NOT NULL,
    limit_amount  NUMERIC(14, 2) NOT NULL,
    CONSTRAINT uk_budgets_category_month UNIQUE (category_id, month_key)
);

CREATE TABLE transactions (
    id               BIGSERIAL PRIMARY KEY,
    amount           NUMERIC(14, 2) NOT NULL,
    type             VARCHAR(16)    NOT NULL,
    source           VARCHAR(32)    NOT NULL,
    status           VARCHAR(24)    NOT NULL,
    merchant         VARCHAR(128),
    upi_app          VARCHAR(64),
    reference_id     VARCHAR(128),
    account_hint     VARCHAR(64),
    category_id      BIGINT REFERENCES categories (id),
    occurred_at      TIMESTAMP      NOT NULL,
    note             VARCHAR(512),
    raw_payload      VARCHAR(1024),
    fingerprint      VARCHAR(128)   NOT NULL UNIQUE,
    device_id        VARCHAR(64)    NOT NULL,
    synced           BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ    NOT NULL,
    updated_at       TIMESTAMPTZ    NOT NULL
);

CREATE INDEX idx_txn_occurred_at ON transactions (occurred_at);
CREATE INDEX idx_txn_fingerprint ON transactions (fingerprint);
CREATE INDEX idx_txn_status ON transactions (status);
