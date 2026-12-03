# Roadmap para desplegar Cuentix en AWS

Cuentix se abre por HTTPS en la IP elástica de una EC2. Docker Compose ejecuta Nginx con Angular y Spring Boot en esa instancia. Nginx reenvía `/api/` a Spring. Spring se conecta por TLS a RDS PostgreSQL 17 en subredes privadas. HTTPS acepta conexiones desde Internet y SSH está limitado a la IP autorizada. El puerto 80 permite la validación de Let’s Encrypt y redirige las demás solicitudes a HTTPS.

## 1. Preparar tu equipo

Ejecuta los bloques locales desde la raíz del repositorio en una misma sesión de Bash. En Windows puedes usar Git Bash con AWS CLI v2, Git, OpenSSH, OpenSSL y curl.

```bash
export AWS_PROFILE=default
region=us-east-1
stack=cuentix-prod
key_name=cuentix-ec2
key="$HOME/.ssh/$key_name"
access_cidr="$(curl -fsS https://checkip.amazonaws.com)/32"

aws sts get-caller-identity --region "$region"
printf 'Acceso SSH autorizado desde %s\n' "$access_cidr"
```

Si aún no tienes una llave registrada en esa región, créala e importa únicamente su parte pública. Para reutilizar una llave registrada, asigna su nombre a `key_name` y la ruta a su archivo privado a `key`.

```bash
mkdir -p "$HOME/.ssh"
ssh-keygen -t ed25519 -f "$key" -C "cuentix-ec2"
public_key="$key.pub"
if command -v cygpath >/dev/null; then public_key=$(cygpath -am "$public_key"); fi
aws ec2 import-key-pair --region "$region" --key-name "$key_name" \
  --public-key-material "fileb://$public_key"
```

## 2. Crear la EC2 y RDS

La plantilla usa una EC2 `t3.medium` para construir las imágenes, una RDS `db.t4g.micro` con 20 GB cifrados y respaldos de siete días, y una IP elástica. Estos recursos generan cargos. Usa la consola y la CLI en la misma región.

```bash
ami=$(aws ec2 describe-images --region "$region" --owners amazon \
  --filters 'Name=name,Values=al2023-ami-2023.*-kernel-*-x86_64' \
    'Name=state,Values=available' 'Name=root-device-type,Values=ebs' \
  --query 'sort_by(Images,&CreationDate)[-1].ImageId' --output text)
printf 'AMI seleccionada: %s\n' "$ami"
db_master=$(openssl rand -hex 24)
```

Si el stack ya existe, reutiliza su contraseña de RDS en `db_master`. El archivo temporal de parámetros se elimina al finalizar el comando. [Parámetros protegidos de CloudFormation](https://docs.aws.amazon.com/AWSCloudFormation/latest/UserGuide/parameters-section-structure.html)

Para migrar una instalación anterior por HTTP, detén su contenedor web con `sudo docker stop cuentix-aws-frontend-1` antes de aplicar el cambio de red. Si la instalación ya usa HTTPS, continúa con el contenedor en ejecución.

```bash
(
  set -e
  umask 077
  parameters=$(mktemp)
  trap 'rm -f -- "$parameters"' EXIT
  printf '["AccessCidr=%s","SshKeyName=%s","InstanceAmi=%s","DatabaseMasterPassword=%s"]\n' \
    "$access_cidr" "$key_name" "$ami" "$db_master" > "$parameters"
  cli_parameters=$parameters
  if command -v cygpath >/dev/null; then cli_parameters=$(cygpath -am "$parameters"); fi
  aws cloudformation deploy --region "$region" --stack-name "$stack" \
    --template-file deploy/aws/stack.yaml \
    --parameter-overrides "file://$cli_parameters" --no-fail-on-empty-changeset
)
```

## 3. Configurar la instancia

Obtén la IP pública y el endpoint de RDS. Cuando SSH muestre la huella por primera vez, compárala con la huella en el registro del sistema de la consola EC2 antes de aceptarla.

```bash
ip=$(aws cloudformation describe-stacks --region "$region" --stack-name "$stack" \
  --query 'Stacks[0].Outputs[?OutputKey==`PublicIp`].OutputValue | [0]' --output text)
db_host=$(aws cloudformation describe-stacks --region "$region" --stack-name "$stack" \
  --query 'Stacks[0].Outputs[?OutputKey==`DatabaseHost`].OutputValue | [0]' --output text)
ssh -i "$key" "ec2-user@$ip" 'sudo cloud-init status --wait && sudo docker compose version'
```

Crea el archivo de configuración en EC2 una sola vez. El comando se detiene si ya existe. Se generan contraseñas separadas para el usuario de la aplicación en PostgreSQL y para el administrador de Cuentix.

```bash
{
  printf 'DB_HOST=%s\nDB_MASTER_PASSWORD=%s\n' "$db_host" "$db_master"
  printf 'CUENTIX_DB_APP_PASSWORD=%s\n' "$(openssl rand -hex 24)"
  printf 'CUENTIX_ADMIN_PASSWORD=%s\n' "$(openssl rand -hex 24)"
} | ssh -i "$key" "ec2-user@$ip" \
  'sudo bash -c "umask 077; set -o noclobber; cat > /opt/cuentix/deployment.env"'
```

Guarda la contraseña maestra de RDS en tu gestor de contraseñas y limpia la variable local con `unset db_master`. El archivo en EC2 es legible solo por root.

## 4. Publicar Cuentix

```bash
bash deploy/aws/release.sh "$ip" "$key" HEAD
```

El script envía la revisión confirmada de Git por SSH. La EC2 construye las dos imágenes, aplica las migraciones pendientes y arranca Docker Compose. En la primera publicación Certbot emite un certificado de Let’s Encrypt para la IP elástica. La publicación comprueba que cargue la página de acceso por HTTPS y que `/api/auth/session` devuelva `401` sin sesión. [Certificados para direcciones IP](https://letsencrypt.org/2026/03/11/shorter-certs-certbot)

Abre `https://<IP-EC2>/auth/login` en el navegador. Consulta la contraseña inicial de Cuentix con el comando siguiente. Entra con el usuario `admin-cuentix` y registra el primer negocio desde la consola.

```bash
ssh -i "$key" "ec2-user@$ip" 'sudo sed -n "s/^CUENTIX_ADMIN_PASSWORD=//p" /opt/cuentix/deployment.env'
```

## 5. Actualizar y verificar

1. Confirma la versión de código en Git y ejecuta de nuevo el comando de publicación con `HEAD`.
2. Comprueba los contenedores con `ssh -i "$key" "ec2-user@$ip" 'sudo docker ps'`. Si falla algo, consulta `sudo docker logs --tail 100 <contenedor>` en EC2.
3. Cada migración queda registrada con su suma de verificación en RDS. Las nuevas versiones deben añadir archivos SQL. Si un despliegue falla al arrancar, el script intenta volver a las imágenes anteriores. RDS conserva las migraciones confirmadas.
4. El primer despliegue inicializa una RDS vacía. Si tienes datos existentes que quieras trasladar, prepara una copia y verifica su versión siguiendo el [manual de migraciones](../../docs/integracion/ejecucion.md). Toma un snapshot de RDS antes de migraciones sobre datos de producción.
5. En EC2, comprueba la próxima renovación con `sudo systemctl list-timers cuentix-tls.timer`. Consulta ejecuciones anteriores con `sudo journalctl -u cuentix-tls.service --no-pager -n 30`. El temporizador comprueba la renovación dos veces al día y Nginx recarga el certificado desde el disco.

La EC2 es el único servidor de aplicación. Los reinicios de la instancia pueden interrumpir el acceso temporalmente. RDS mantiene los datos fuera del disco de EC2.
