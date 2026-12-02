# Verificación de los casos de prueba SI642

Pruebas ejecutadas el 30 de noviembre de 2026 mediante la API de Spring Boot con PostgreSQL 17. Se usó una base aislada, con migraciones V0–V7 y cuentas sintéticas independientes. Las fechas, precios, tasas y límites de cada caso provienen del informe parcial. El cálculo de referencia se hizo fuera del motor de Cuentix con base 30/360 y redondeo monetario a dos decimales.

## Casos financieros

| Caso | Cálculo de referencia | Resultado en la aplicación |
| --- | --- | --- |
| 1. Pago único puntual | S/ 500 × (1 + 0,18)^(25/360) = **S/ 505,78**. Interés compensatorio de S/ 5,78. | Compra del 10/03, corte del 15/03, vencimiento y pago del 05/04. Recibo por **S/ 505,78**, mora de S/ 0,00 y cuota cancelada. |
| 2. Pago único tardío | S/ 505,78 × 0,36 × 10/360 = **S/ 5,06** de mora. Total de **S/ 510,84**. | Pago el 15/04 con 10 días comerciales de atraso. Recibo por **S/ 510,84**, mora de **S/ 5,06** y cuota cancelada. El listado al corte conserva la mora cobrada. |
| 3. Cuotas con TEA de 24 % | S/ 1 200 × 1,24^(14/360) = **S/ 1 210,08** de capital tras la gracia. Se aplica la tasa mensual equivalente al cronograma francés. | S/ 316,32 en las primeras tres cuotas y S/ 316,33 en la última. Persistieron los vencimientos del 20/04, 20/05, 20/06 y 20/07. Total de **S/ 1 265,29**. |
| 4. Cuotas en USD con TNA de 18 % | Tasa mensual de 1,5 %. USD 3 000 × 1,015^(20/30) = **USD 3 029,93** de capital tras la gracia. | USD 531,83 en las primeras cinco cuotas y USD 531,82 en la última. Persistieron los vencimientos del día 21, de abril a septiembre. Total de **USD 3 190,97**. |

En los casos 1 y 2, el informe muestra S/ 501,15 como subtotal teórico al corte. La aplicación registra S/ 505,78 como capital más interés compensatorio hasta el vencimiento y lo desglosa en S/ 500,00 de capital y S/ 5,78 de interés. El total es el mismo. En los casos 3 y 4, el día de pago del ciclo coincide con el de corte. Los cronogramas del informe y del sistema sitúan la primera cuota un mes después de ese día.

## Caso 5. Validaciones

| Subcaso | Resultado observado |
| --- | --- |
| a | Rechazó una compra de S/ 400,00 con S/ 300,00 disponibles. |
| b | Rechazó ocho cuotas cuando el máximo de la cuenta era seis. |
| c | Rechazó un precio a crédito de S/ 900,00 con precio al contado de S/ 1 000,00. |
| d | Rechazó una compra futura, la cotización de un pago futuro y su confirmación. |
| e | Rechazó pagar S/ 300,00 de los S/ 505,78 exigibles. |
| f | Aceptó 0 % de tasa compensatoria y moratoria. Rechazó tasas negativas. El parcial indicaba un mínimo mayor que cero. |
| g | Rechazó 0 y 32. Aceptó 29 y 31 para el corte y para el pago. La aplicación usa el rango 1–31. La tabla del caso parcial indicaba 1–28. |
| h | Rechazó el pago en cuotas de un producto configurado para pago único. |
| i | Rechazó un DNI de siete dígitos. |
| j | Rechazó un teléfono de ocho dígitos. |
| k | Rechazó contraseñas de cinco y siete caracteres y las que excedían 72 bytes. Aceptó ocho caracteres. El parcial indicaba seis como mínimo. |
| l | Rechazó un RUC de doce dígitos. |
| m | Rechazó una moneda sin registro en el catálogo. |
| n | Rechazó un ítem con cantidad cero. |
| o | Rechazó S/ 505,78 cuando el vencimiento con mora exigía S/ 510,84. |
| p | Registró una compra por los S/ 300,00 disponibles y persistió la deuda de S/ 1 000,00. |
| q | Aceptó cotizar seis cuotas cuando el máximo era seis. |
| r | Aceptó el mismo precio para contado y crédito. |
| s | Aceptó corte el día 1 y pago el día 28. |

Los importes y fechas de los cuatro casos financieros coincidieron. En el caso 5, los subcasos f, g y k documentan diferencias entre el informe parcial y las reglas que aplica Cuentix.
