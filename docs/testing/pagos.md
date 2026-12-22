# Verificación de pagos, reembolsos y notificaciones

## Confirmación de reserva

Cuando el pago simulado se aprueba, `PaymentService` confirma la solicitud y llama una vez a `notifyOfConfirmation`. Este método crea una notificación `RESERVA_CONFIRMADA` para el propietario y otra para el inquilino.

La prueba `PaymentServiceIntegrationTest.approvedPaymentConfirmsRequestAndNotifiesEachRecipientOnce` recorre el flujo de pago con Spring Boot, H2 y la pasarela simulada real. Comprueba que la solicitud queda confirmada y que se guarda exactamente una notificación para cada destinatario.

La prueba `UserNotificationServiceTest.confirmationCreatesOneNotificationForOwnerAndOneForTenant` verifica también el servicio de notificaciones de forma aislada.

## Estados del pago

- Un pago pendiente puede completarse o fallar.
- Un pago fallido o pendiente puede iniciar un reintento.
- Un pago completado puede reembolsarse.
- Un pago reembolsado no puede iniciar otro intento.
- Las transiciones no permitidas lanzan `IllegalStateException`.

Las transiciones de dominio se verifican en `PaymentTest`; `PaymentServiceIntegrationTest.failedPaymentCanBeRetriedAndCreatesOnlyOneConfirmationPerRecipient` cubre el fallo inicial y el reintento exitoso sobre los repositorios reales.

## Reembolso y rechazo de solicitudes

El requisito literal «si es denegada: devolver el dinero» no coincide con el flujo implementado: el pago se realiza después de que el propietario apruebe la solicitud. Si el propietario la rechaza, todavía no existe un cobro y no hay importe que reembolsar.

La cancelación por el inquilino de una reserva confirmada antes del día de entrada aplica la política anunciada en la pantalla de pago. Si corresponde devolver un importe positivo, el pago pasa a `REEMBOLSADO` y registra el importe devuelto. En una cancelación sin devolución, el pago sigue completado. El movimiento de dinero es simulado. Consulta las [políticas y su verificación](../technical/README.md#política-de-cancelación-y-reembolsos-issue-132).
