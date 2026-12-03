#!/usr/bin/env bash
set -euo pipefail
umask 077

source_dir=$1
revision=$2
public_ip=$3

base=/opt/cuentix
release_dir="$base/releases/$revision"
exec 9>"$base/deploy.lock"
flock -w 30 9
if [[ ! -r $base/deployment.env ]]; then
  echo 'Configura /opt/cuentix/deployment.env según el roadmap antes de publicar.' >&2
  exit 1
fi

# shellcheck source=/dev/null
source "$base/deployment.env"
if [[ ! ${DB_HOST:-} =~ ^[a-zA-Z0-9.-]+$ || ! ${DB_MASTER_PASSWORD:-} =~ ^[A-Za-z0-9]{24,64}$ ||
      ! ${CUENTIX_DB_APP_PASSWORD:-} =~ ^[A-Za-z0-9]{32,64}$ || ! ${CUENTIX_ADMIN_PASSWORD:-} =~ ^[A-Za-z0-9]{32,64}$ ]]; then
  echo 'Revisa los valores de /opt/cuentix/deployment.env según el roadmap.' >&2
  exit 1
fi
if [[ ! -d $release_dir ]]; then
  mv -- "$source_dir" "$release_dir"
fi

export CUENTIX_RELEASE=$revision
export CUENTIX_PUBLIC_IP=$public_ip CUENTIX_TLS_DIR="$base/tls"
export CUENTIX_DB_APP_USER=cuentix_app CUENTIX_ADMIN_USER=admin-cuentix
export CUENTIX_DB_APP_PASSWORD CUENTIX_ADMIN_PASSWORD
export CUENTIX_RUNTIME_ENV="$base/runtime.env" CUENTIX_RDS_CA="$base/rds-ca.pem"
curl --fail --silent --show-error --retry 5 \
  https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem -o "$base/rds-ca.next"
chmod 0644 "$base/rds-ca.next"
mv -f -- "$base/rds-ca.next" "$CUENTIX_RDS_CA"
printf 'DB_URL=jdbc:postgresql://%s:5432/cuentix?sslmode=verify-full&sslrootcert=/run/cuentix/rds-ca.pem\nDB_USERNAME=%s\nDB_PASSWORD=%s\n' \
  "$DB_HOST" "$CUENTIX_DB_APP_USER" "$CUENTIX_DB_APP_PASSWORD" > "$CUENTIX_RUNTIME_ENV.next"
mv -f -- "$CUENTIX_RUNTIME_ENV.next" "$CUENTIX_RUNTIME_ENV"

compose_file="$release_dir/deploy/aws/compose.yaml"
docker compose -f "$compose_file" config --quiet
docker build --tag "cuentix-backend:$CUENTIX_RELEASE" "$release_dir/Cuentix"
docker build --tag "cuentix-frontend:$CUENTIX_RELEASE" "$release_dir/Cuentix-front"

export PGHOST=$DB_HOST PGPORT=5432 PGDATABASE=cuentix PGUSER=cuentix_owner PGPASSWORD=$DB_MASTER_PASSWORD
export PGSSLMODE=verify-full PGSSLROOTCERT=$CUENTIX_RDS_CA PGCONNECT_TIMEOUT=10
bash "$release_dir/deploy/aws/migrate.sh"
PGUSER=$CUENTIX_DB_APP_USER PGPASSWORD=$CUENTIX_DB_APP_PASSWORD psql -X -qAt \
  -v ON_ERROR_STOP=1 -c 'SELECT count(*) FROM public.rol' >/dev/null
unset PGUSER PGPASSWORD DB_MASTER_PASSWORD CUENTIX_DB_APP_USER CUENTIX_DB_APP_PASSWORD CUENTIX_ADMIN_USER CUENTIX_ADMIN_PASSWORD
bash "$release_dir/deploy/aws/tls.sh" issue "$public_ip"

connect_to="$public_ip:443:127.0.0.1:443"
if ! docker compose -f "$compose_file" up -d --no-build --wait --wait-timeout 180 ||
    ! curl --fail --silent --show-error --max-time 10 --connect-to "$connect_to" "https://$public_ip/auth/login" --output /dev/null ||
    [[ $(curl --silent --show-error --max-time 10 --connect-to "$connect_to" "https://$public_ip/api/auth/session" --output /dev/null --write-out '%{http_code}') != 401 ]]; then
  docker compose -f "$compose_file" ps -a
  previous=$(readlink "$base/current" || true)
  if [[ -n $previous && $previous != "$release_dir" ]]; then
    echo 'La nueva revisión no arrancó. Se intentará restablecer la revisión anterior.' >&2
    CUENTIX_RELEASE=${previous##*/} docker compose -f "$compose_file" \
      up -d --no-build --wait --wait-timeout 180
  fi
  exit 1
fi

ln -sfn -- "$release_dir" "$base/current"
install -m 0644 "$release_dir/deploy/aws/cuentix-tls."{service,timer} /etc/systemd/system/
systemctl daemon-reload
systemctl enable --now cuentix-tls.timer
docker compose -f "$compose_file" ps
