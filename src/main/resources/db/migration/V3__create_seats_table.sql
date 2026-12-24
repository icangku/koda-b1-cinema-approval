CREATE TABLE seats (
    id BIGSERIAL PRIMARY KEY,
    studio_id BIGINT NOT NULL,
    seat_number VARCHAR(10) NOT NULL,
    row_label VARCHAR(5) NOT NULL,
    seat_type VARCHAR(30) NOT NULL DEFAULT 'REGULAR',
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_seats_studio
        FOREIGN KEY (studio_id) REFERENCES studios(id) ON DELETE CASCADE,
    CONSTRAINT uq_seats_studio_seat_number UNIQUE (studio_id, seat_number)
);

CREATE INDEX idx_seats_studio_id ON seats(studio_id);