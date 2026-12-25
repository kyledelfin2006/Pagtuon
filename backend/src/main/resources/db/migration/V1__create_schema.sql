CREATE TABLE users (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         varchar(254) NOT NULL UNIQUE,
    password_hash varchar(100) NOT NULL,
    display_name  varchar(50)  NOT NULL,
    role          varchar(20)  NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
    created_at    timestamptz  NOT NULL DEFAULT now()
);

-- Scenario, step and lesson ids point at files in content/, so they have no foreign key.
CREATE TABLE scenario_progress (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id      bigint       NOT NULL REFERENCES users (id),
    scenario_id  varchar(100) NOT NULL,
    current_step varchar(100) NOT NULL,
    status       varchar(20)  NOT NULL CHECK (status IN ('IN_PROGRESS', 'COMPLETED')),
    xp_earned    integer      CHECK (xp_earned BETWEEN 50 AND 100),
    started_at   timestamptz  NOT NULL DEFAULT now(),
    completed_at timestamptz,
    UNIQUE (user_id, scenario_id),
    -- XP and the completion date exist exactly when the scenario is completed.
    CHECK ((status = 'COMPLETED') = (xp_earned IS NOT NULL)),
    CHECK ((status = 'COMPLETED') = (completed_at IS NOT NULL))
);

CREATE TABLE attempts (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     bigint       NOT NULL REFERENCES users (id),
    scenario_id varchar(100) NOT NULL,
    step_id     varchar(100) NOT NULL,
    answer_json jsonb        NOT NULL,
    correct     boolean      NOT NULL,
    created_at  timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX attempts_by_step ON attempts (user_id, scenario_id, step_id);

CREATE TABLE hint_usage (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     bigint       NOT NULL REFERENCES users (id),
    scenario_id varchar(100) NOT NULL,
    step_id     varchar(100) NOT NULL,
    hint_level  integer      NOT NULL CHECK (hint_level BETWEEN 1 AND 3),
    cost        integer      NOT NULL CHECK (cost >= 0),
    created_at  timestamptz  NOT NULL DEFAULT now(),
    UNIQUE (user_id, scenario_id, step_id, hint_level)
);

CREATE TABLE quiz_passes (
    user_id   bigint       NOT NULL REFERENCES users (id),
    lesson_id varchar(100) NOT NULL,
    passed_at timestamptz  NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, lesson_id)
);

CREATE TABLE skills_earned (
    user_id     bigint       NOT NULL REFERENCES users (id),
    skill       varchar(200) NOT NULL,
    scenario_id varchar(100) NOT NULL,
    earned_at   timestamptz  NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, skill)
);
