CREATE TABLE users (
    id         BIGSERIAL    PRIMARY KEY,
    full_name  VARCHAR(150) NOT NULL,
    email      VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE wallets (
    id         BIGSERIAL      PRIMARY KEY,
    user_id    BIGINT         NOT NULL REFERENCES users(id),
    balance    NUMERIC(19, 4) NOT NULL DEFAULT 0.0000 CHECK (balance >= 0),
    currency   VARCHAR(3)     NOT NULL DEFAULT 'EGP',
    status     VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'FROZEN')),
    version    BIGINT         NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE TABLE transactions (
    id           BIGSERIAL      PRIMARY KEY,
    wallet_id    BIGINT         NOT NULL REFERENCES wallets(id),
    type         VARCHAR(20)    NOT NULL CHECK (type IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER_IN', 'TRANSFER_OUT')),
    amount       NUMERIC(19, 4) NOT NULL CHECK (amount > 0),
    reference_id UUID           NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_wallets_user_id ON wallets(user_id);
CREATE INDEX idx_transactions_wallet_created_at ON transactions(wallet_id, created_at DESC);
CREATE INDEX idx_transactions_reference_id ON transactions(reference_id);
