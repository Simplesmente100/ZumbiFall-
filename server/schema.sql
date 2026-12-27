-- AFTERFALL Dedicated Server PostgreSQL Schema (Phase 4)
-- Supports up to 20 simultaneous players per shard at 20 Hz tick rate.

CREATE TABLE IF NOT EXISTS worlds (
    world_id       UUID PRIMARY KEY,
    mode           TEXT NOT NULL CHECK (mode IN ('COMPETITIVE', 'COOPERATIVE')),
    seed           BIGINT NOT NULL,
    game_day       INT NOT NULL DEFAULT 1,
    time_of_day    REAL NOT NULL DEFAULT 16.5,
    weather        TEXT NOT NULL DEFAULT 'CLEAR',
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS players (
    player_id      UUID PRIMARY KEY,
    account_id     TEXT UNIQUE NOT NULL,
    display_name   TEXT NOT NULL,
    reputation     INT NOT NULL DEFAULT 10,
    kills_count    INT NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS player_world_state (
    world_id       UUID REFERENCES worlds(world_id) ON DELETE CASCADE,
    player_id      UUID REFERENCES players(player_id) ON DELETE CASCADE,
    pos_x          REAL NOT NULL,
    pos_y          REAL NOT NULL,
    pos_z          REAL NOT NULL,
    rot_y          REAL NOT NULL,
    health         REAL NOT NULL DEFAULT 100,
    hunger         REAL NOT NULL DEFAULT 90,
    thirst         REAL NOT NULL DEFAULT 90,
    radiation      REAL NOT NULL DEFAULT 0,
    is_fractured   BOOLEAN NOT NULL DEFAULT FALSE,
    is_bleeding    BOOLEAN NOT NULL DEFAULT FALSE,
    inventory_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    unlocked_tech  JSONB NOT NULL DEFAULT '[]'::jsonb,
    offline_shield_until TIMESTAMPTZ,
    PRIMARY KEY (world_id, player_id)
);

CREATE TABLE IF NOT EXISTS buildings (
    building_id    UUID PRIMARY KEY,
    world_id       UUID REFERENCES worlds(world_id) ON DELETE CASCADE,
    owner_id       UUID REFERENCES players(player_id) ON DELETE SET NULL,
    alliance_id    UUID,
    building_type  TEXT NOT NULL,
    pos_x          REAL NOT NULL,
    pos_y          REAL NOT NULL,
    pos_z          REAL NOT NULL,
    rot_y          REAL NOT NULL,
    hp             REAL NOT NULL,
    fuel_seconds   REAL NOT NULL DEFAULT 0,
    energy_stored  REAL NOT NULL DEFAULT 0,
    crop_progress  REAL NOT NULL DEFAULT 0,
    chunk_x        INT NOT NULL,
    chunk_z        INT NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_buildings_chunk
    ON buildings (world_id, chunk_x, chunk_z);

CREATE TABLE IF NOT EXISTS alliances (
    alliance_id    UUID PRIMARY KEY,
    world_id       UUID REFERENCES worlds(world_id) ON DELETE CASCADE,
    name           TEXT NOT NULL,
    leader_id      UUID REFERENCES players(player_id)
);

CREATE TABLE IF NOT EXISTS seasonal_rankings (
    season_id      INT NOT NULL,
    world_id       UUID REFERENCES worlds(world_id) ON DELETE CASCADE,
    player_id      UUID REFERENCES players(player_id) ON DELETE CASCADE,
    survival_days  INT NOT NULL DEFAULT 0,
    score          BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (season_id, world_id, player_id)
);
