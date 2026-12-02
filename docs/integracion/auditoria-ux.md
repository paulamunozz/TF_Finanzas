# Auditoría UX de Cuentix

La revisión inicial recorrió las rutas públicas y los tres perfiles en Edge, tanto con los datos disponibles en Docker como con operaciones sintéticas en PostgreSQL. Se contrastaron los flujos con los controladores y permisos existentes antes de modificar la interfaz.

| Experiencia | Hallazgo inicial | Decisión de diseño |
| --- | --- | --- |
| Acceso y registro | La pantalla de entrada usa una tarjeta aislada, no permite verificar la contraseña y ofrece poca orientación ante problemas de acceso. | Definir una composición de acceso consistente, añadir visibilidad de contraseña y explicar las opciones reales de asistencia. |
| Inicio del cliente | El reporte abre una tabla de compras sin deuda consolidada, fecha de pago prioritaria ni progreso. | Crear un inicio con la obligación por atender, importes por moneda y movimientos recientes. Mantener el historial como una vista navegable. |
| Acuerdos, compra y cuota | El recorrido requiere pasar de tablas densas a listas de importes con el mismo peso visual. | Separar los montos principales del desglose y mostrar el orden y estado de las cuotas con una línea de tiempo. |
| Perfil | Datos, edición y baja tienen estilos y jerarquías distintos. | Usar el lenguaje común de formularios y mantener la confirmación de baja existente. |
| Comercio | La cartera ya calcula saldos y cobros, pero los accesos y la navegación móvil necesitan una jerarquía común con el resto del producto. | Concentrar accesos en la navegación, dar prioridad a obligaciones vencidas y aplicar las mismas superficies, estados y estilos de tabla. |
| Administración | El acceso inicial abre la lista de negocios. No hay indicadores, cartera supervisable, directorio ni explicación de permisos. | Crear una consola separada con operaciones reales, cartera, directorio de usuarios, negocios, soporte y matriz de permisos. |
| Ayuda y notificaciones | Las solicitudes de soporte ya tienen un flujo funcional. No existe una fuente para notificaciones de actividad general. | Integrar la ayuda con la navegación y mantener la confirmación de envío. La actividad administrativa usa recibos registrados. |

Spring protege las rutas administrativas y vincula los datos del cliente a su sesión. Los roles persistidos son administrador, cliente y negocio. La base conserva fechas de pago y recibos. Para publicar un historial de quién cambió una cuenta o un rol, haría falta registrar el actor, el evento y su fecha. Una recuperación automática requiere un canal de contacto previamente verificado y tokens de un solo uso.

## Revisión posterior al rediseño

| Recorrido | Resultado de la segunda revisión |
| --- | --- |
| Acceso, registro y asistencia | Formularios con jerarquía compartida, entrada de contraseña verificable y acceso al panel correspondiente al perfil. La ayuda identifica las opciones de acceso disponibles. |
| Inicio, compras y acuerdos del cliente | La primera lectura destaca la cuota por atender. Los saldos se muestran por moneda y distinguen la mora del avance programado. El desglose de la compra, la línea de tiempo y el perfil se pueden recorrer desde el mismo menú. |
| Cartera, clientes, catálogo y compras del negocio | El panel pone primero los vencimientos que requieren atención. En móvil, las filas de clientes muestran los datos y las acciones sin desbordar. El diálogo de pago destaca el total y conserva el desglose de las obligaciones. |
| Consola administrativa | Los indicadores consultan la cartera y los recibos de la base. La alerta de vencidos abre la cartera con el filtro aplicado. La operación financiera corresponde al comercio. La consola permite consultar y gestionar los accesos de negocios conforme a los permisos existentes. |
| Ayuda y soporte | El asistente usa los nombres actuales de la navegación. El formulario muestra confirmación de envío y la bandeja administrativa muestra las solicitudes registradas. |

La revisión de Edge recorrió 29 rutas y estados de navegación a 390, 768, 1024 y 1440 px. En las 116 visitas, el ancho del documento se mantuvo dentro de la ventana. Se verificaron por teclado el asistente y, a 390 y 1440 px, el diálogo de pago, incluido el retorno del foco al cerrarlo. El formato de importes de Angular usa la configuración regional de Perú. Se confirmó un pago completo en PostgreSQL con datos sintéticos, se compararon los saldos del inicio del cliente con sus cuotas y se verificaron los permisos cruzados entre los tres perfiles. Pasaron 23 pruebas de Angular y 17 de Spring, estas últimas tanto con H2 como con PostgreSQL. La recuperación automática de clientes y la bitácora de cambios por usuario requieren las capacidades descritas arriba.
