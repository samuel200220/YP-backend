--liquibase formatted sql

-- Tables resolved through the tenant schema search path. Shared user and
-- artist identity tables remain in public.

--changeset yowpainter:tenant-001-artworks
CREATE TABLE IF NOT EXISTS artwork (
    id UUID PRIMARY KEY,
    artist_id UUID NOT NULL,
    organization_id UUID,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    technique VARCHAR(255),
    style VARCHAR(255),
    dimensions VARCHAR(255),
    tags JSONB,
    status VARCHAR(255) NOT NULL,
    view_count INTEGER NOT NULL DEFAULT 0,
    like_count INTEGER NOT NULL DEFAULT 0,
    published_at TIMESTAMP,
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS artwork_image (
    id UUID PRIMARY KEY,
    artwork_id UUID NOT NULL REFERENCES artwork (id) ON DELETE CASCADE,
    image_url VARCHAR(255) NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS artwork_video (
    id UUID PRIMARY KEY,
    artwork_id UUID NOT NULL REFERENCES artwork (id) ON DELETE CASCADE,
    video_url VARCHAR(255) NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS artwork_comment (
    id UUID PRIMARY KEY,
    artwork_id UUID NOT NULL REFERENCES artwork (id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.app_user (id),
    content TEXT NOT NULL,
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS artwork_like (
    id UUID PRIMARY KEY,
    artwork_id UUID NOT NULL REFERENCES artwork (id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.app_user (id),
    created_at TIMESTAMP,
    CONSTRAINT uq_artwork_like_artwork_user UNIQUE (artwork_id, user_id)
);

--changeset yowpainter:tenant-002-shop
CREATE TABLE IF NOT EXISTS product (
    id UUID PRIMARY KEY,
    artist_id UUID NOT NULL,
    artwork_id UUID UNIQUE REFERENCES artwork (id),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    price NUMERIC NOT NULL DEFAULT 0,
    stock_quantity INTEGER NOT NULL DEFAULT 1,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    organization_id UUID
);

CREATE TABLE IF NOT EXISTS shop_order (
    id UUID PRIMARY KEY,
    buyer_id UUID NOT NULL,
    status VARCHAR(255) NOT NULL,
    total_amount NUMERIC NOT NULL DEFAULT 0,
    shipping_address VARCHAR(255),
    organization_id UUID,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS order_item (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES shop_order (id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES product (id),
    quantity INTEGER NOT NULL DEFAULT 1,
    unit_price NUMERIC NOT NULL
);

CREATE TABLE IF NOT EXISTS payment (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    reference_id UUID NOT NULL,
    reference_type VARCHAR(255) NOT NULL,
    amount NUMERIC NOT NULL,
    currency VARCHAR(255) NOT NULL DEFAULT 'XAF',
    status VARCHAR(255) NOT NULL,
    provider_reference VARCHAR(255),
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

--changeset yowpainter:tenant-003-events
CREATE TABLE IF NOT EXISTS event (
    id UUID PRIMARY KEY,
    artist_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    poster_url VARCHAR(255),
    start_date_time TIMESTAMP NOT NULL,
    end_date_time TIMESTAMP NOT NULL,
    location VARCHAR(255),
    type VARCHAR(255),
    max_capacity INTEGER NOT NULL DEFAULT 0,
    reserved_count INTEGER NOT NULL DEFAULT 0,
    ticket_price NUMERIC NOT NULL DEFAULT 0,
    status VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS reservation (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL REFERENCES event (id) ON DELETE CASCADE,
    user_id UUID NOT NULL,
    status VARCHAR(255) NOT NULL,
    reserved_at TIMESTAMP,
    payment_id UUID
);

CREATE TABLE IF NOT EXISTS ticket (
    id UUID PRIMARY KEY,
    reservation_id UUID NOT NULL UNIQUE REFERENCES reservation (id) ON DELETE CASCADE,
    qr_code_data VARCHAR(255) NOT NULL UNIQUE,
    qr_code_image_url VARCHAR(255),
    is_scanned BOOLEAN NOT NULL DEFAULT FALSE,
    scanned_at TIMESTAMP
);

--changeset yowpainter:tenant-004-artist-content
CREATE TABLE IF NOT EXISTS news (
    id UUID PRIMARY KEY,
    artist_id UUID NOT NULL,
    title VARCHAR(255),
    comment TEXT NOT NULL,
    image_url VARCHAR(255),
    video_url VARCHAR(255),
    media_type VARCHAR(255) NOT NULL,
    published_at TIMESTAMP,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS subscription (
    id UUID PRIMARY KEY,
    artist_id UUID NOT NULL UNIQUE,
    plan VARCHAR(255) NOT NULL DEFAULT 'FREE',
    start_date TIMESTAMP,
    end_date TIMESTAMP,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS notification (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    message VARCHAR(255) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_artwork_artist_id ON artwork (artist_id);
CREATE INDEX IF NOT EXISTS idx_event_artist_id ON event (artist_id);
CREATE INDEX IF NOT EXISTS idx_notification_user_created ON notification (user_id, created_at DESC);
