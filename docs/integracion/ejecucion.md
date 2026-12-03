# Ejecución

Requisitos: JDK 17 completo, Node compatible con Angular 22 y npm; PostgreSQL y cliente psql.
Maven Wrapper está en Cuentix. En este equipo se usó Node 26.13.0 y JDK temurin-17.0.21.

## Base de datos

Usar una base local de desarrollo y un usuario propio con permisos para el esquema.
Las migraciones son SQL versionado. Docker Compose las ejecuta al inicializar un volumen vacío.
En un volumen o una base existentes se aplican manualmente.

- **Base vacía manual**. Ejecutar V0 a V9 en orden desde `Cuentix/src/main/resources/db/migration`.
- **Base existente**. Respaldar y aplicar únicamente las versiones pendientes, de V1 a V9, en una
  copia antes de actualizar. Si V2 está pendiente, resolver previamente los duplicados de `usuario.codigo`
  indicados en esa migración. Si la base está en V5, aplicar `V6__ventas_al_contado.sql` y
  `V7__solicitudes_soporte.sql` en orden antes de ejecutar V8 y V9.
  V8 amplía los giros del catálogo. V9 conserva el nombre, la unidad y el precio unitario de los
  productos al confirmar nuevas compras. El precio histórico que no se registró queda sin valor.
- **Verificación**. Registrar las versiones aplicadas y volver a arrancar Spring con
  `spring.jpa.hibernate.ddl-auto=validate`. V6 añade una clave de confirmación para registrar cada venta
  al contado una sola vez por cuenta. Las ventas anteriores se identifican por `contado_credito = false`.
  V7 crea la tabla de solicitudes que recibe el administrador en `/admin/soporte`.

```powershell
psql -h localhost -U <usuario> -d db_cuentix -v ON_ERROR_STOP=1 -f <archivo.sql>
```

## Spring Boot

Desde Cuentix, PowerShell:

```powershell
$env:JAVA_HOME='C:\ruta\al\jdk-17'
$env:DB_URL='jdbc:postgresql://localhost:5432/db_cuentix'
$env:DB_USERNAME='<usuario>'
$env:DB_PASSWORD='<contraseña local>'
.\mvnw.cmd spring-boot:run
```

Backend: http://127.0.0.1:8080. No guardar valores reales en Git.
En HTTPS establecer SESSION_COOKIE_SECURE=true. Desplegar Angular y /api bajo el mismo origen;
el proxy de desarrollo no forma parte del build de producción. No se habilita CORS abierto.

## Angular

Desde Cuentix-front:

```powershell
npm.cmd ci --no-audit --no-fund
npm.cmd start
```

Abrir http://localhost:4200/auth/login. El proxy /api apunta al puerto 8080.
Registrar un cliente en /auth/register. El administrador puede dar de alta un negocio desde
/admin/negocios. La ruta legada POST /registrarNegocio usa NegocioDTO.
Los roles mantienen los IDs originales: 1 administrador, 2 cliente, 3 negocio.
El formulario de cuentas vincula un DNI ya registrado; no crea identidades ni contraseñas de terceros.
La identidad personal se edita desde el perfil del cliente, no desde el negocio.
El catálogo exige una unidad de medida configurada. Cuenta y cuotas se consultan por sesión.

## Pruebas

```powershell
# Desde Cuentix
.\mvnw.cmd -B test
# Desde Cuentix-front
npm.cmd run build
npm.cmd test -- --watch=false
# Con ng serve activo y Playwright disponible:
node scripts/browser-smoke.cjs
```

Para instalar Playwright sin modificar el proyecto:
npm.cmd exec --yes --package=@playwright/test -- playwright --version.
Asignar PLAYWRIGHT_MODULE al directorio node_modules/playwright de esa instalación, o instalarlo
localmente con npm install --no-save --package-lock=false playwright. Usa Chrome ya instalado.
No se requieren credenciales reales para las pruebas: H2 y fixtures HTTP están aislados.
