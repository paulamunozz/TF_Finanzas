#!/usr/bin/env bash
set -euo pipefail

tls_dir=/opt/cuentix/tls
bootstrap=cuentix-acme-bootstrap
frontend=cuentix-aws-frontend-1
script_dir=$(cd -- "$(dirname -- "$0")" && pwd)

certbot() {
  docker run --rm -v "$tls_dir/letsencrypt:/etc/letsencrypt" \
    -v "$tls_dir/acme:/var/www/acme" certbot/certbot:v5.10.0 "$@"
}

prepare() {
  install -d -m 0755 "$tls_dir/acme"
  install -d -m 0700 "$tls_dir/letsencrypt"
  if [[ $(docker inspect --format '{{.State.Running}}' "$bootstrap" 2>/dev/null || true) == true ]]; then
    return
  fi
  if [[ $(docker inspect --format '{{.State.Running}}' "$frontend" 2>/dev/null || true) == true ]]; then
    docker stop "$frontend"
  fi
  install -m 0644 "$script_dir/nginx-acme.conf" "$tls_dir/nginx-acme.conf"
  docker run --rm -d --name "$bootstrap" --publish 80:80 \
    -v "$tls_dir/nginx-acme.conf:/etc/nginx/conf.d/default.conf:ro" \
    -v "$tls_dir/acme:/var/www/acme:ro" nginx:stable-alpine
}

case ${1:-} in
  prepare)
    prepare
    ;;
  issue)
    if [[ ! -s $tls_dir/letsencrypt/live/cuentix-ip/fullchain.pem ]]; then
      prepare
      certbot certonly --non-interactive --agree-tos --register-unsafely-without-email \
        --preferred-profile shortlived --webroot --webroot-path /var/www/acme \
        --cert-name cuentix-ip --ip-address "$2"
    fi
    if [[ $(docker inspect --format '{{.State.Running}}' "$bootstrap" 2>/dev/null || true) == true ]]; then
      docker stop "$bootstrap"
    fi
    ;;
  renew)
    exec 9>/opt/cuentix/deploy.lock
    flock -w 120 9
    certbot renew --non-interactive --quiet --cert-name cuentix-ip
    docker exec "$frontend" nginx -t
    docker exec "$frontend" nginx -s reload
    ;;
  *)
    echo 'Uso: tls.sh prepare | issue <IPv4> | renew' >&2
    exit 2
    ;;
esac
