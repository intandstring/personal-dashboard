CREATE TABLE budget_category (
    code       VARCHAR(32) PRIMARY KEY,
    label      VARCHAR(64) NOT NULL,
    icon       VARCHAR(64) NOT NULL,
    -- Income categories add to the balance; expense categories spend it.
    is_income  BOOLEAN     NOT NULL DEFAULT false,
    -- Named palette slot for the expense pie (resolved to hex per theme in the
    -- frontend, like icons). NULL renders as the neutral "other" gray.
    color      VARCHAR(16),
    sort_order INT         NOT NULL DEFAULT 0,
    is_default BOOLEAN     NOT NULL DEFAULT false
);

INSERT INTO budget_category (code, label, icon, is_income, color, sort_order, is_default) VALUES
    ('SALARY',        'Salary',        'briefcase',     true,  NULL,      1, false),
    ('OTHER_INCOME',  'Other income',  'circle-plus',   true,  NULL,      2, false),
    ('HOUSING',       'Housing',       'house',         false, 'blue',    3, false),
    ('GROCERIES',     'Groceries',     'shopping-cart', false, 'green',   4, true),
    ('TRANSPORT',     'Transport',     'car',           false, 'yellow',  5, false),
    ('ENTERTAINMENT', 'Entertainment', 'clapperboard',  false, 'magenta', 6, false),
    ('SUBSCRIPTIONS', 'Subscriptions', 'repeat',        false, 'aqua',    7, false),
    ('OTHER',         'Other',         'ellipsis',      false, NULL,      8, false);

CREATE TABLE budget_entry (
    id         BIGSERIAL PRIMARY KEY,
    category   VARCHAR(32)   NOT NULL REFERENCES budget_category (code),
    amount     NUMERIC(12,2) NOT NULL CHECK (amount > 0),
    date       DATE          NOT NULL,
    note       VARCHAR(200),
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- The widget always reads one month at a time.
CREATE INDEX idx_budget_entry_date ON budget_entry (date);
