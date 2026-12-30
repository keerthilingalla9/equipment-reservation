-- =====================================================
-- V1: Initial Database Schema
-- Equipment Reservation API
-- Database: PostgreSQL
-- =====================================================


-- =====================================================
-- 1. USERS
-- =====================================================

CREATE TABLE users (
    id UUID PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_user_role
        CHECK (role IN ('USER', 'MANAGER'))
);


-- =====================================================
-- 2. EQUIPMENT POOLS
-- =====================================================

CREATE TABLE equipment_pools (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    offboarded_at TIMESTAMPTZ,

    CONSTRAINT chk_pool_offboarded_at
        CHECK (
            (active = TRUE AND offboarded_at IS NULL)
            OR
            (active = FALSE AND offboarded_at IS NOT NULL)
        )
);


-- =====================================================
-- 3. EQUIPMENT INSTANCES
-- =====================================================

CREATE TABLE equipment_instances (
    id UUID PRIMARY KEY,
    pool_id UUID NOT NULL,
    asset_tag VARCHAR(100) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    offboarded_at TIMESTAMPTZ,

    CONSTRAINT fk_equipment_pool
        FOREIGN KEY (pool_id)
        REFERENCES equipment_pools(id),

    CONSTRAINT chk_equipment_status
        CHECK (status IN ('ACTIVE', 'OFFBOARDED')),

    CONSTRAINT chk_equipment_offboarded_at
        CHECK (
            (status = 'ACTIVE' AND offboarded_at IS NULL)
            OR
            (status = 'OFFBOARDED' AND offboarded_at IS NOT NULL)
        )
);


-- =====================================================
-- 4. RESERVATIONS
-- =====================================================

CREATE TABLE reservations (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    pool_id UUID NOT NULL,
    quantity INTEGER NOT NULL,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_reservation_user
        FOREIGN KEY (user_id)
        REFERENCES users(id),

    CONSTRAINT fk_reservation_pool
        FOREIGN KEY (pool_id)
        REFERENCES equipment_pools(id),

    CONSTRAINT chk_reservation_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_reservation_time
        CHECK (end_time > start_time),

    CONSTRAINT chk_reservation_status
        CHECK (status IN ('CONFIRMED', 'CANCELLED'))
);


-- =====================================================
-- 5. MAINTENANCE WINDOWS
-- =====================================================

CREATE TABLE maintenance_windows (
    id UUID PRIMARY KEY,
    equipment_instance_id UUID NOT NULL,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    reason VARCHAR(500),
    created_by UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_maintenance_equipment
        FOREIGN KEY (equipment_instance_id)
        REFERENCES equipment_instances(id),

    CONSTRAINT fk_maintenance_created_by
        FOREIGN KEY (created_by)
        REFERENCES users(id),

    CONSTRAINT chk_maintenance_time
        CHECK (end_time > start_time)
);


-- =====================================================
-- 6. NOTIFICATIONS
-- =====================================================

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    reservation_id UUID NOT NULL,
    event_id UUID NOT NULL,
    type VARCHAR(50) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMPTZ,

    CONSTRAINT fk_notification_user
        FOREIGN KEY (user_id)
        REFERENCES users(id),

    CONSTRAINT fk_notification_reservation
        FOREIGN KEY (reservation_id)
        REFERENCES reservations(id),

    CONSTRAINT uq_notification_event
        UNIQUE (reservation_id, event_id)
);


-- =====================================================
-- 7. INDEXES
-- =====================================================

-- Equipment lookup by pool and status
CREATE INDEX idx_equipment_pool_status
    ON equipment_instances(pool_id, status);


-- Reservation lookup by user
CREATE INDEX idx_reservation_user
    ON reservations(user_id);


-- Reservation availability lookup
CREATE INDEX idx_reservation_pool_status_time
    ON reservations(pool_id, status, start_time, end_time);


-- Maintenance lookup by equipment and time
CREATE INDEX idx_maintenance_equipment_time
    ON maintenance_windows(equipment_instance_id, start_time, end_time);


-- Notification lookup by user
CREATE INDEX idx_notification_user_created
    ON notifications(user_id, created_at DESC);


-- Unread notification lookup
CREATE INDEX idx_notification_unread
    ON notifications(user_id, created_at DESC)
    WHERE read_at IS NULL;


-- =====================================================
-- END OF V1 MIGRATION
-- =====================================================
