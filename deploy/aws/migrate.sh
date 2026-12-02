#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C

script_dir=$(cd -- "$(dirname -- "$0")" && pwd)
migration_dir="$script_dir/../../Cuentix/src/main/resources/db/migration"
shopt -s nullglob
migrations=("$migration_dir"/V*__*.sql)
if [[ ${#migrations[@]} -eq 0 ]]; then
  echo 'No se encontraron migraciones SQL de Cuentix.' >&2
  exit 1
fi

mapfile -t migrations < <(printf '%s\n' "${migrations[@]}" | sort -V)
for migration in "${migrations[@]}"; do
  if [[ ! ${migration##*/} =~ ^V(0|[1-9][0-9]*)__[A-Za-z0-9_]+\.sql$ ]]; then
    printf 'Nombre de migración inválido: %s\n' "${migration##*/}" >&2
    exit 1
  fi
done

sql_file=$(mktemp)
trap 'rm -f -- "$sql_file"' EXIT
cat > "$sql_file" <<'SQL'
BEGIN;
SET LOCAL search_path = public;
SELECT pg_advisory_xact_lock(427018930);
SELECT to_regclass('cuentix_deploy.schema_history') IS NULL AS no_history,
       EXISTS (SELECT 1 FROM pg_class WHERE relnamespace = 'public'::regnamespace
               AND relkind IN ('r', 'p', 'v', 'm', 'S', 'f')) AS has_existing_schema
\gset
\if :no_history
  \if :has_existing_schema
    DO $$ BEGIN RAISE EXCEPTION 'La base contiene objetos y no tiene historial de migraciones de Cuentix AWS'; END $$;
  \endif
  CREATE SCHEMA cuentix_deploy;
  CREATE TABLE cuentix_deploy.schema_history (
    version integer PRIMARY KEY,
    filename text NOT NULL,
    checksum text NOT NULL,
    applied_at timestamptz NOT NULL DEFAULT clock_timestamp()
  );
\endif
SQL

for migration in "${migrations[@]}"; do
  filename=${migration##*/}
  version=${filename%%__*}
  read -r checksum _ < <(sha256sum < "$migration")
  cat >> "$sql_file" <<SQL
SELECT count(*) = 0 AS pending,
       coalesce(bool_or(filename <> '$filename' OR checksum <> '$checksum'), false) AS modified
FROM cuentix_deploy.schema_history WHERE version = ${version#V}
\gset
\if :modified
  DO \$\$ BEGIN RAISE EXCEPTION 'La migración registrada $filename no coincide con su archivo'; END \$\$;
\endif
\if :pending
  \echo Aplicando $filename
SQL
  # La transacción global registra el DDL y su versión en el mismo commit.
  sed -E '/^[[:space:]]*(BEGIN|COMMIT);[[:space:]]*$/d' "$migration" >> "$sql_file"
  printf '\nINSERT INTO cuentix_deploy.schema_history(version, filename, checksum) VALUES (%s, '\''%s'\'', '\''%s'\'');\n\\endif\n' \
    "${version#V}" "$filename" "$checksum" >> "$sql_file"
done

cat "$script_dir/provision.sql" >> "$sql_file"
printf '\nCOMMIT;\n' >> "$sql_file"
psql -X -q -v ON_ERROR_STOP=1 -v VERBOSITY=terse -f "$sql_file"
