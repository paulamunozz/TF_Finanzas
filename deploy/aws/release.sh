#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 2 || $# -gt 3 ]]; then
  echo 'Uso: bash deploy/aws/release.sh <IP-EC2> <llave-SSH> [revisión-git]' >&2
  exit 2
fi

ip=$1
key=$2
if [[ ! $ip =~ ^([0-9]{1,3}\.){3}[0-9]{1,3}$ || ! -r $key ]]; then
  echo 'Indica la IPv4 de EC2 y la ruta a la llave privada SSH.' >&2
  exit 2
fi

cd "$(git rev-parse --show-toplevel)"
revision=$(git rev-parse --verify --end-of-options "${3:-HEAD}^{commit}")
git cat-file -e "$revision:deploy/aws/apply-release.sh"

remote_script=$(cat <<'BASH'
set -euo pipefail
umask 077
work=$(mktemp -d /opt/cuentix/upload.XXXXXX)
trap 'rm -rf -- "$work"' EXIT
tar -xzf - -C "$work"
bash "$work/deploy/aws/apply-release.sh" "$work" "$1" "$2"
BASH
)
printf -v remote_command 'sudo -n bash -c %q cuentix %q %q' "$remote_script" "$revision" "$ip"
git archive --format=tar.gz "$revision" Cuentix Cuentix-front deploy/aws |
  ssh -T -o IdentitiesOnly=yes -i "$key" "ec2-user@$ip" "$remote_command"

curl --fail --silent --show-error --max-time 10 "https://$ip/auth/login" --output /dev/null
status=$(curl --silent --show-error --max-time 10 "https://$ip/api/auth/session" --output /dev/null --write-out '%{http_code}')
if [[ $status != 401 ]]; then
  printf 'Se esperaba HTTP 401 en /api/auth/session, se recibió %s.\n' "$status" >&2
  exit 1
fi
printf 'Cuentix disponible en https://%s/auth/login (revisión %s)\n' "$ip" "$revision"
