CREATE TABLE movies (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    synopsis TEXT,
    genre VARCHAR(60) NOT NULL,
    duration_minutes INT NOT NULL CHECK (duration_minutes > 0),
    rating VARCHAR(20) NOT NULL,
    release_date DATE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_movies_title_release_date UNIQUE (title, release_date)
);

CREATE INDEX idx_movies_title ON movies(title);
CREATE INDEX idx_movies_genre ON movies(genre);
CREATE INDEX idx_movies_is_active ON movies(is_active);
