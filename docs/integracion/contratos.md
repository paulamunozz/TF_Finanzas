# Contratos de integración

Todas las rutas /api funcionan en el mismo origen. Cookie JSESSIONID HttpOnly; token de sesión
en X-Cuentix-CSRF para escrituras. La sesión del servidor decide identidad, rol y propiedad.

| Ruta                                                                                              | Método         | Uso                                     | Autorización                               |
| ------------------------------------------------------------------------------------------------- | -------------- | --------------------------------------- | ------------------------------------------ |
| /api/auth/login                                                                                   | POST           | Credenciales y sesión nueva             | Público                                    |
| /api/auth/register                                                                                | POST           | Registro cliente con BCrypt             | Público                                    |
| /api/auth/session                                                                                 | GET            | Recuperar identidad y token actuales    | Sesión activa                              |
| /api/logout                                                                                       | POST           | Invalidar sesión                        | Sesión y CSRF                              |
| /api/cliente/mi-perfil                                                                            | GET/PUT        | Perfil propio                           | Cliente, CSRF en PUT                       |
| /api/cliente/mi-cuenta                                                                            | DELETE         | Desactivar con contraseña actual        | Cliente y CSRF                             |
| /api/cliente/mis-acuerdos                                                                         | GET            | Acuerdos propios                        | Cliente y token                            |
| /api/cliente/mis-compras                                                                          | GET            | Compras propias                         | Cliente                                    |
| /api/cliente/mis-compras/{id}                                                                     | GET            | Productos/cuotas y mora                 | Propiedad verificada                       |
| /api/business/context                                                                             | GET            | Negocio de la sesión                    | Negocio                                    |
| /api/clients                                                                                      | GET/POST       | Listar/crear cuentas para DNI existente | Negocio propio; administrador puede listar |
| /api/clients/{id}                                                                                 | GET/PUT/DELETE | Consultar/modificar/desactivar cuenta   | Negocio propietario o administrador        |
| /api/catalog                                                                                      | GET/POST       | Catálogo propio                         | Negocio                                    |
| /api/catalog/{id}                                                                                 | PUT/DELETE     | Modificar/desactivar producto           | Propietario o administrador                |
| /api/purchases                                                                                    | GET            | Historial                               | Filtrado por negocio                       |
| /api/purchases/{id}                                                                               | GET            | Compra y productos                      | Propietario o administrador                |
| /api/business/purchases/quote                                                                     | POST           | Cotizar compra al contado o a crédito  | Propietario y CSRF                         |
| /api/business/purchases                                                                           | POST           | Confirmar compra al contado o a crédito | Propietario y CSRF                        |
| /api/business/cash-sales/summary?month=AAAA-MM                                                     | GET            | Cantidad e importe al contado por moneda | Negocio de la sesión                     |
| /api/payments                                                                                     | GET            | Cuotas; filtros clientId/purchaseId     | Propiedad de cuenta/compra                 |
| /api/payments/{id}                                                                                | GET            | Detalle cuota                           | Propietario o administrador                |
| /api/payments/{id}/cancel                                                                         | POST           | Cancelar si es la única obligación pendiente del vencimiento | Propietario y CSRF |
| /api/clients/{accountId}/payments/{dueDate}/quote?paidAt=AAAA-MM-DD                                 | GET            | Cotizar todas las obligaciones, la mora, el interés, el capital y el total | Propietario o administrador |
| /api/clients/{accountId}/payments/{dueDate}/confirm                                                | POST           | Confirmar el pago conjunto y devolver el recibo | Propietario y CSRF |
| ClientView de Manuel combina identidad y acuerdo. Para representar varias cuentas por persona,    |
| id y los campos clientId de PurchaseView/PaymentView identifican CuentaCredito.id; dni identifica |
| la persona. Esta adaptación evita consolidar monedas o condiciones de cuentas diferentes.         |
| El nombre mostrado siempre procede de Cliente; el negocio no modifica identidad personal.         |
| La tasa compensatoria se proyecta mensual, preservando su equivalencia; la moratoria se presenta  |
| anual. Las tasas históricas de Compra se congelan al confirmar.                                   |
| Los endpoints legados se conservan con autorización. Registrar compra a crédito delega en el      |
| mismo flujo financiero; el identificador del borrador se conserva y no se permite refinalizar.    |
| Registrar negocio sigue disponible en /registrarNegocio con NegocioDTO. No se inventó una         |
| pantalla administrativa que no existía en las ramas inspeccionadas.                               |

El cuerpo de confirmación contiene `paidAt` (fecha efectiva), `amount` (importe completo),
`installmentIds` (IDs de todas las obligaciones cotizadas) y `requestKey` (UUID).
Repetir el mismo cuerpo devuelve el recibo original. Si cambian las obligaciones o se vuelve a
usar la clave para otro pago, la API responde 409. Un importe distinto al cotizado se rechaza con 400.
La ruta legada `PUT /pagarCuota` aplica la misma restricción de pago completo.

Para una compra al contado, enviar `mode: "cash"`, el ID de la cuenta activa, la fecha de compra
y los ítems con sus cantidades. La cotización usa el precio al contado y devuelve un cronograma
vacío. Para confirmar, enviar también la cotización en `expected` y un UUID en `requestKey`.
Si cambia el importe o la moneda, el servidor devuelve 409 y pide una nueva cotización.
Repetir la confirmación con la misma clave y los mismos datos devuelve la compra guardada.
La venta se registra como pagada sin generar cuotas ni deuda.
