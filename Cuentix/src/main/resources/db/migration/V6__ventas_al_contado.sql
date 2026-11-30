BEGIN;

ALTER TABLE compra ADD COLUMN clave_confirmacion UUID;
ALTER TABLE compra ADD CONSTRAINT compra_cuenta_clave_confirmacion_unique
    UNIQUE (cc_id, clave_confirmacion);

COMMIT;
