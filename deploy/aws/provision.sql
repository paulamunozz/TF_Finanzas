\getenv app_user CUENTIX_DB_APP_USER
\getenv app_password CUENTIX_DB_APP_PASSWORD
\getenv admin_user CUENTIX_ADMIN_USER
\getenv admin_password CUENTIX_ADMIN_PASSWORD

REVOKE CREATE ON SCHEMA public FROM PUBLIC;
SELECT format('CREATE ROLE %I LOGIN', :'app_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'app_user')
\gexec
SELECT format('ALTER ROLE %I PASSWORD %L', :'app_user', :'app_password')
\gexec
GRANT USAGE ON SCHEMA public TO :"app_user";
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO :"app_user";
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO :"app_user";

CREATE EXTENSION IF NOT EXISTS pgcrypto;
WITH initial_user AS (
    INSERT INTO public.usuario (codigo, contrasena, estado, rol_id)
    SELECT :'admin_user', crypt(:'admin_password', gen_salt('bf', 12)), true, 1
    WHERE NOT EXISTS (SELECT 1 FROM public.usuario WHERE rol_id = 1)
    RETURNING id_usuario
)
INSERT INTO public.admin (usuario_id)
SELECT id_usuario FROM initial_user;
