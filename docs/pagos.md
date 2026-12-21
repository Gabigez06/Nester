# Pago de solicitudes de alquiler — alcance inicial

## Objetivo

Definir cómo se simularán los pagos de las solicitudes de alquiler aprobadas por el propietario. Esta fase no realiza cobros reales ni guarda datos financieros.

## Alcance

- El propietario debe aprobar la solicitud antes de que el inquilino pueda pagar.
- La aprobación no inicia un cobro automático: se notifica al inquilino para que elija un método y complete el pago.
- Se contemplan tarjeta de crédito, tarjeta de débito y PayPal como métodos seleccionables.
- El pago es simulado mediante una única pasarela interna. El formulario acepta únicamente datos ficticios de prueba; no almacena ni registra números de tarjeta, códigos de seguridad ni credenciales de PayPal.
- Para tarjeta, el titular, la caducidad y el código de seguridad son datos temporales de la simulación. Para PayPal solo se solicita un correo de prueba, nunca una contraseña.
- Desde que se aprueba la solicitud y hasta que el pago se completa, las fechas permanecen bloqueadas para otras solicitudes.

## Importe

El servidor calcula el total a partir del precio por noche del inmueble y las fechas de la reserva. No se debe confiar en un importe enviado por el navegador.

## Estados del pago

- `PENDIENTE`: el intento de pago se ha iniciado.
- `COMPLETADO`: el pago simulado ha terminado correctamente.
- `FALLIDO`: el pago simulado no se ha completado.
- `REEMBOLSADO`: el pago simulado completado se ha devuelto tras cancelar una reserva.

## Datos de prueba y resultado

- Tarjetas de crédito y débito: `0000000000000001` simula un pago aprobado y `0000000000000002` simula un pago fallido. El formulario también pide un titular ficticio, una caducidad actual o futura y un código de seguridad de tres dígitos.
- PayPal: `aprobado@nester.test` simula un pago aprobado y `rechazado@nester.test` simula un pago fallido.
- La caducidad de tarjeta se introduce como `MM/AA` (por ejemplo, `08/28`) y debe corresponder al mes actual o a uno futuro. Los errores de formato se muestran sin borrar los valores introducidos.
- Cualquier otro número o correo se rechaza como dato de prueba no válido. Un rechazo simulado usa los datos específicos indicados arriba y se muestra como un resultado fallido del pago.
- Los datos introducidos solo se usan para decidir el resultado y no se guardan en la entidad `Payment` ni en registros de aplicación.

## Flujo básico

1. El inquilino envía una solicitud de alquiler y el propietario la revisa.
2. Si el propietario la rechaza, no se realiza ningún pago.
3. Si la aprueba, se notifica al inquilino y las fechas quedan bloqueadas mientras se completa el pago.
4. El inquilino selecciona tarjeta o PayPal e introduce los datos ficticios correspondientes. El servidor calcula el importe y registra el intento como `PENDIENTE`.
5. La pasarela simulada determina el resultado a partir de los datos de prueba. Si se aprueba, el pago pasa a `COMPLETADO` y la reserva queda confirmada.
6. Si se rechaza, el pago pasa a `FALLIDO`; el inquilino puede iniciar otro intento. Las fechas siguen bloqueadas hasta que el pago se complete.
7. Si el inquilino cancela una reserva confirmada antes de la entrada, el pago pasa a `REEMBOLSADO` y se notifica al inquilino y al propietario.

## Fuera de alcance por ahora

- Integración con una pasarela real.
- Integración con una pasarela real para procesar cobros y reembolsos.
- Reservas inmediatas que no requieren aprobación del propietario.
- Almacenamiento de datos de tarjetas o cuentas de PayPal.
