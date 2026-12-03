INSERT INTO giro (nombre)
SELECT candidate.nombre
FROM (VALUES
    ('Bodega y minimercado'),
    ('Panadería y pastelería'),
    ('Frutería y verdulería'),
    ('Carnicería, pollería y pescadería'),
    ('Bazar y librería'),
    ('Licorería'),
    ('Peluquería y cuidado personal'),
    ('Servicios de barrio')
) AS candidate(nombre)
WHERE NOT EXISTS (
    SELECT 1 FROM giro g WHERE lower(trim(g.nombre)) = lower(candidate.nombre)
);
