BEGIN;

ALTER TABLE item
    ADD COLUMN nombre_pactado VARCHAR(255),
    ADD COLUMN unidad_pactada VARCHAR(255),
    ADD COLUMN precio_unitario_pactado NUMERIC;

COMMIT;
