CREATE TABLE IF NOT EXISTS lockers (
    id         INTEGER PRIMARY KEY,
    name       TEXT    NOT NULL UNIQUE,
    location   TEXT,
    ip_address TEXT,
    kind       TEXT    NOT NULL DEFAULT 'rifle' CHECK (kind IN ('rifle', 'pistol')),
    capacity   INTEGER NOT NULL DEFAULT 5 CHECK (capacity BETWEEN 1 AND 5),
    sensor_start INTEGER NOT NULL DEFAULT 1 CHECK (sensor_start BETWEEN 1 AND 5),
    sensor_reverse INTEGER NOT NULL DEFAULT 0 CHECK (sensor_reverse IN (0, 1)),
    last_seen  TEXT
) STRICT;

CREATE TABLE IF NOT EXISTS users (
    id         INTEGER PRIMARY KEY,
    name       TEXT    NOT NULL,
    service_no TEXT    NOT NULL UNIQUE,
    role       TEXT    NOT NULL CHECK (role IN ('admin', 'requester')),
    password_hash TEXT,
    active     INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
    created_at TEXT    NOT NULL,
    updated_at TEXT    NOT NULL
) STRICT;

CREATE TABLE IF NOT EXISTS face_enrollment_requests (
    id            INTEGER PRIMARY KEY,
    name          TEXT    NOT NULL,
    service_no    TEXT    NOT NULL,
    face_refs     TEXT    NOT NULL,
    model_version TEXT    NOT NULL,
    status        TEXT    NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'approved', 'rejected')),
    decided_by    INTEGER REFERENCES users (id),
    created_at    TEXT    NOT NULL,
    decided_at    TEXT
) STRICT;

CREATE UNIQUE INDEX IF NOT EXISTS one_pending_face_request_per_service_no
ON face_enrollment_requests (service_no) WHERE status = 'pending';

CREATE TABLE IF NOT EXISTS slots (
    id         INTEGER PRIMARY KEY,
    locker_id  INTEGER NOT NULL REFERENCES lockers (id),
    slot_no    INTEGER NOT NULL CHECK (slot_no BETWEEN 1 AND 5),
    sensor_id  INTEGER NOT NULL UNIQUE,
    reading    INTEGER CHECK (reading IN (0, 1, 2)),
    sensor_pos INTEGER CHECK (sensor_pos BETWEEN 1 AND 5),
    active     INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
    created_at TEXT    NOT NULL,
    updated_at TEXT    NOT NULL,
    UNIQUE (locker_id, slot_no)
) STRICT;

CREATE TABLE IF NOT EXISTS face_enrollments (
    id            INTEGER PRIMARY KEY,
    user_id       INTEGER NOT NULL REFERENCES users (id),
    face_ref      TEXT    NOT NULL,
    model_version TEXT    NOT NULL,
    enrolled_by   INTEGER REFERENCES users (id),
    created_at    TEXT    NOT NULL,
    revoked_at    TEXT
) STRICT;

CREATE TABLE IF NOT EXISTS requests (
    id                 INTEGER PRIMARY KEY,
    requester_id       INTEGER NOT NULL REFERENCES users (id),
    requested_locker_id INTEGER REFERENCES lockers (id),
    kind               TEXT CHECK (kind IN ('pistol', 'rifle')),
    slot_id            INTEGER REFERENCES slots (id),
    status             TEXT    NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'approved', 'rejected', 'collected', 'returned', 'expired', 'cancelled')),
    reason             TEXT,
    admin_note         TEXT,
    decided_by         INTEGER REFERENCES users (id),
    valid_until        TEXT,
    expected_return_at TEXT,
    created_at         TEXT    NOT NULL,
    decided_at         TEXT,
    collected_at       TEXT,
    returned_at        TEXT,
    closed_at          TEXT,
    close_note         TEXT
) STRICT;

CREATE TABLE IF NOT EXISTS events (
    id          INTEGER PRIMARY KEY,
    occurred_at TEXT    NOT NULL,
    type        TEXT    NOT NULL,
    user_id     INTEGER REFERENCES users (id),
    slot_id     INTEGER REFERENCES slots (id),
    request_id  INTEGER REFERENCES requests (id),
    details     TEXT
) STRICT;

CREATE TABLE IF NOT EXISTS maintenance_jobs (
    id          INTEGER PRIMARY KEY,
    user_id     INTEGER NOT NULL REFERENCES users (id),
    status      TEXT    NOT NULL DEFAULT 'assigned' CHECK (status IN ('requested', 'assigned', 'active', 'finished', 'cancelled')),
    assigned_by INTEGER REFERENCES users (id),
    created_at  TEXT    NOT NULL,
    started_at  TEXT,
    ended_at    TEXT
) STRICT;

CREATE UNIQUE INDEX IF NOT EXISTS one_open_maintenance_per_user
ON maintenance_jobs (user_id) WHERE status IN ('requested', 'assigned', 'active');

CREATE TABLE IF NOT EXISTS maintenance_changes (
    id        INTEGER PRIMARY KEY,
    job_id    INTEGER NOT NULL REFERENCES maintenance_jobs (id),
    locker_id INTEGER NOT NULL REFERENCES lockers (id),
    action    TEXT    NOT NULL CHECK (action IN ('remove_sensor', 'add_sensor', 'replace_sensor')),
    slot_no   INTEGER CHECK (slot_no BETWEEN 1 AND 5)
) STRICT;

CREATE TABLE IF NOT EXISTS maintenance_snapshots (
    job_id       INTEGER NOT NULL REFERENCES maintenance_jobs (id),
    locker_id    INTEGER NOT NULL REFERENCES lockers (id),
    capacity     INTEGER NOT NULL,
    guns_present INTEGER NOT NULL,
    PRIMARY KEY (job_id, locker_id)
) STRICT;


CREATE TABLE IF NOT EXISTS settings (
    key   TEXT PRIMARY KEY,
    value TEXT NOT NULL
) STRICT;