--liquibase formatted sql

-- Initial public schema. Tables are idempotent so this baseline can also
-- initialize databases whose tables were previously created by Hibernate.

--changeset yowpainter:public-001-app-users
CREATE TABLE IF NOT EXISTS public.app_user (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(255),
    last_name VARCHAR(255),
    profile_picture_url VARCHAR(255),
    bio TEXT,
    role VARCHAR(255),
    created_at TIMESTAMP,
    reset_token VARCHAR(255),
    reset_token_expiry TIMESTAMP,
    kernel_user_id UUID
);

CREATE TABLE IF NOT EXISTS public.artist (
    id UUID PRIMARY KEY REFERENCES public.app_user (id) ON DELETE CASCADE,
    slug VARCHAR(255) NOT NULL UNIQUE,
    artist_name VARCHAR(255) NOT NULL,
    banner_url VARCHAR(255),
    location VARCHAR(255),
    status VARCHAR(255),
    tenant_id UUID,
    organization_id UUID,
    kernel_actor_id UUID,
    payout_phone VARCHAR(255),
    payout_network VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS public.refresh_token (
    id UUID PRIMARY KEY,
    token VARCHAR(255) NOT NULL UNIQUE,
    user_id UUID UNIQUE REFERENCES public.app_user (id),
    expiry_date TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE IF NOT EXISTS public.pending_provision_session (
    id UUID PRIMARY KEY,
    mfa_token VARCHAR(1000) NOT NULL,
    kernel_actor_id_override UUID,
    created_at TIMESTAMP NOT NULL
);

--changeset yowpainter:public-002-artworks
CREATE TABLE IF NOT EXISTS public.artwork (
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

CREATE TABLE IF NOT EXISTS public.artwork_image (
    id UUID PRIMARY KEY,
    artwork_id UUID NOT NULL REFERENCES public.artwork (id) ON DELETE CASCADE,
    image_url VARCHAR(255) NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS public.artwork_video (
    id UUID PRIMARY KEY,
    artwork_id UUID NOT NULL REFERENCES public.artwork (id) ON DELETE CASCADE,
    video_url VARCHAR(255) NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS public.artwork_comment (
    id UUID PRIMARY KEY,
    artwork_id UUID NOT NULL REFERENCES public.artwork (id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.app_user (id),
    content TEXT NOT NULL,
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS public.artwork_like (
    id UUID PRIMARY KEY,
    artwork_id UUID NOT NULL REFERENCES public.artwork (id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.app_user (id),
    created_at TIMESTAMP,
    CONSTRAINT uq_artwork_like_artwork_user UNIQUE (artwork_id, user_id)
);

--changeset yowpainter:public-003-shop
CREATE TABLE IF NOT EXISTS public.product (
    id UUID PRIMARY KEY,
    artist_id UUID NOT NULL,
    artwork_id UUID UNIQUE REFERENCES public.artwork (id),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    price NUMERIC NOT NULL DEFAULT 0,
    stock_quantity INTEGER NOT NULL DEFAULT 1,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    kernel_product_id UUID,
    organization_id UUID
);

CREATE TABLE IF NOT EXISTS public.shop_order (
    id UUID PRIMARY KEY,
    buyer_id UUID NOT NULL,
    status VARCHAR(255) NOT NULL,
    total_amount NUMERIC NOT NULL DEFAULT 0,
    shipping_address VARCHAR(255),
    kernel_sales_order_id UUID,
    organization_id UUID,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS public.order_item (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES public.shop_order (id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES public.product (id),
    quantity INTEGER NOT NULL DEFAULT 1,
    unit_price NUMERIC NOT NULL
);

CREATE TABLE IF NOT EXISTS public.invoice (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL UNIQUE REFERENCES public.shop_order (id),
    invoice_number VARCHAR(255) NOT NULL UNIQUE,
    amount NUMERIC NOT NULL,
    currency VARCHAR(255) NOT NULL DEFAULT 'XAF',
    status VARCHAR(255) NOT NULL,
    pdf_url VARCHAR(255),
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS public.payment (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    reference_id UUID NOT NULL,
    reference_type VARCHAR(255) NOT NULL,
    amount NUMERIC NOT NULL,
    currency VARCHAR(255) NOT NULL DEFAULT 'XAF',
    status VARCHAR(255) NOT NULL,
    provider_reference VARCHAR(255),
    kernel_order_id VARCHAR(255),
    idempotency_key VARCHAR(255) UNIQUE,
    provider VARCHAR(255),
    method VARCHAR(255),
    redirect_url VARCHAR(1024),
    phone_number VARCHAR(255),
    tenant_id VARCHAR(255),
    invoice_id UUID,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);

--changeset yowpainter:public-004-events
CREATE TABLE IF NOT EXISTS public.event (
    id UUID PRIMARY KEY,
    artist_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    poster_url VARCHAR(255),
    start_date_time TIMESTAMP NOT NULL,
    end_date_time TIMESTAMP NOT NULL,
    location VARCHAR(255),
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    type VARCHAR(255),
    max_capacity INTEGER NOT NULL DEFAULT 0,
    reserved_count INTEGER NOT NULL DEFAULT 0,
    ticket_price NUMERIC NOT NULL DEFAULT 0,
    status VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS public.reservation (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL REFERENCES public.event (id) ON DELETE CASCADE,
    user_id UUID NOT NULL,
    status VARCHAR(255) NOT NULL,
    reserved_at TIMESTAMP,
    payment_id UUID
);

CREATE TABLE IF NOT EXISTS public.ticket (
    id UUID PRIMARY KEY,
    reservation_id UUID NOT NULL UNIQUE REFERENCES public.reservation (id) ON DELETE CASCADE,
    qr_code_data VARCHAR(255) NOT NULL UNIQUE,
    qr_code_image_url VARCHAR(255),
    is_scanned BOOLEAN NOT NULL DEFAULT FALSE,
    scanned_at TIMESTAMP
);

--changeset yowpainter:public-005-artist-content
CREATE TABLE IF NOT EXISTS public.news (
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

CREATE TABLE IF NOT EXISTS public.subscription (
    id UUID PRIMARY KEY,
    artist_id UUID NOT NULL UNIQUE,
    plan VARCHAR(255) NOT NULL DEFAULT 'FREE',
    start_date TIMESTAMP,
    end_date TIMESTAMP,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS public.notification (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    message VARCHAR(255) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP
);

--changeset yowpainter:public-006-wallets
CREATE TABLE IF NOT EXISTS public.wallet (
    id UUID PRIMARY KEY,
    artist_id UUID NOT NULL UNIQUE REFERENCES public.artist (id) ON DELETE CASCADE,
    balance NUMERIC NOT NULL DEFAULT 0,
    currency VARCHAR(10) DEFAULT 'XAF',
    last_updated_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS public.wallet_transaction (
    id UUID PRIMARY KEY,
    wallet_id UUID NOT NULL REFERENCES public.wallet (id) ON DELETE CASCADE,
    amount NUMERIC NOT NULL,
    type VARCHAR(255) NOT NULL,
    reference_id UUID,
    description VARCHAR(255),
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS public.chat_room (
    id UUID PRIMARY KEY,
    chat_id VARCHAR(255) NOT NULL UNIQUE,
    sender_id UUID NOT NULL REFERENCES public.app_user (id),
    recipient_id UUID NOT NULL REFERENCES public.app_user (id),
    created_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS public.chat_message (
    id UUID PRIMARY KEY,
    chat_id VARCHAR(255) NOT NULL,
    sender_id UUID NOT NULL REFERENCES public.app_user (id),
    recipient_id UUID NOT NULL REFERENCES public.app_user (id),
    content TEXT NOT NULL,
    timestamp TIMESTAMP NOT NULL,
    status VARCHAR(50)
);

CREATE INDEX IF NOT EXISTS idx_artwork_artist_id ON public.artwork (artist_id);
CREATE INDEX IF NOT EXISTS idx_event_artist_id ON public.event (artist_id);
CREATE INDEX IF NOT EXISTS idx_notification_user_created ON public.notification (user_id, created_at DESC);
