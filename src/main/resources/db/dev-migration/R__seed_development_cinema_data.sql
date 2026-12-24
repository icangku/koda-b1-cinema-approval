INSERT INTO cinemas (id, name, city, address)
VALUES
    (1, 'Koda Cinema Grand Indonesia', 'Jakarta', 'Jl. M.H. Thamrin No.1, Jakarta Pusat'),
    (2, 'Koda Cinema Paris Van Java', 'Bandung', 'Jl. Sukajadi No.131-139, Bandung')
ON CONFLICT (id) DO NOTHING;

INSERT INTO studios (id, cinema_id, name, studio_type, capacity)
VALUES
    (1, 1, 'Studio 1', 'IMAX', 120),
    (2, 1, 'Studio 2', 'REGULAR', 80),
    (3, 2, 'Studio 1', 'PREMIERE', 40)
ON CONFLICT (id) DO NOTHING;

INSERT INTO seats (studio_id, seat_number, row_label, seat_type, is_available)
VALUES
    (1, 'A1', 'A', 'REGULAR', TRUE),
    (1, 'A2', 'A', 'REGULAR', TRUE),
    (1, 'B1', 'B', 'VIP', TRUE),
    (2, 'A1', 'A', 'REGULAR', TRUE),
    (3, 'A1', 'A', 'PREMIERE', TRUE)
ON CONFLICT (studio_id, seat_number) DO NOTHING;

SELECT setval(pg_get_serial_sequence('cinemas', 'id'), COALESCE((SELECT MAX(id) FROM cinemas), 1));
SELECT setval(pg_get_serial_sequence('studios', 'id'), COALESCE((SELECT MAX(id) FROM studios), 1));
SELECT setval(pg_get_serial_sequence('seats', 'id'), COALESCE((SELECT MAX(id) FROM seats), 1));

INSERT INTO movies (id, title, synopsis, genre, duration_minutes, rating, release_date, is_active)
VALUES
    (1, 'Interstellar: Beyond Time', 'A team of explorers travel through a wormhole in space.', 'SCI_FI', 169, 'PG-13', '2024-11-07', TRUE),
    (2, 'The Grand Jakarta Heist', 'An action-packed thriller set in downtown Jakarta.', 'ACTION', 125, 'R', '2025-02-14', TRUE)
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('movies', 'id'), COALESCE((SELECT MAX(id) FROM movies), 1));