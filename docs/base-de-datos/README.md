# Modelo de datos de Cuentix

PostgreSQL 17 con las migraciones V0–V9. El esquema de la aplicación contiene **19 tablas, 128 columnas y 22 claves foráneas**. El inicializador local de Docker añade la tabla auxiliar `docker_demo_setup`.

- [Diagrama entidad–relación](Diagrama-de-base-de-datos-V9.pdf)
- [Diccionario completo en PDF](Diccionario-de-datos-V9.pdf)
- [Diccionario completo en CSV](Diccionario-de-datos-V9.csv)
- [Migraciones que definen el esquema](../../Cuentix/src/main/resources/db/migration)

V8 amplía el catálogo de giros. V9 guarda en `item` el nombre, la unidad y el precio unitario pactados cuando se confirma una compra. Los precios unitarios que nunca se registraron quedan nulos. Las compras al contado y a crédito admiten una clave de confirmación en `compra.clave_confirmacion`.

El diccionario contiene los nombres físicos de los campos, su tipo en PostgreSQL, la nulabilidad, la generación de identificadores, las claves y la descripción. El diagrama muestra las relaciones y su cardinalidad.
