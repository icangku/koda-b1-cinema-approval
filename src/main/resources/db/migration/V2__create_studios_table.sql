CREATE TABLE studios (
    id BIGSERIAL PRIMARY KEY,
    cinema_id BIGINT NOT NULL,
    name VARCHAR(80) NOT NULL,
    studio_type VARCHAR(40) NOT NULL,
    capacity INT NOT NULL CHECK (capacity > 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_studios_cinema
        FOREIGN KEY (cinema_id) REFERENCES cinemas(id) ON DELETE CASCADE,
    CONSTRAINT uq_studios_cinema_name UNIQUE (cinema_id, name)
);

CREATE INDEX idx_studios_cinema_id ON studios(cinema_id);