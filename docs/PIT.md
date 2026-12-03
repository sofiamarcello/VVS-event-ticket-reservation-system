# Análisis de la calidad de las pruebas con PIT (mutación)

## 1. Herramienta y configuración

Se ha incorporado **PIT (Pitest)** al proyecto mediante su plugin de Maven. Genera mutantes (pequeños cambios en el código, como negar una condición o eliminar una llamada) y comprueba si las pruebas existentes los detectan ("matan"). Un mutante que sobrevive indica una prueba que no verifica lo suficiente.

Configuración utilizada:

- **Paquetes mutados**: `service`, `repository` y `model`.
- **Paquetes excluidos**: `api` y `util`.
- **Pruebas ejecutadas**: las de integración. Las pruebas etiquetadas `known-bug` se **excluyen**, porque fallan a propósito al detectar errores ya conocidos y PIT exige que la batería parta en verde.
- **Comando**: `mvn clean test-compile org.pitest:pitest-maven:mutationCoverage`

```xml
<!-- [COMPLETAR: pegar aquí el bloque <plugin> de pitest-maven del pom.xml] -->
```

Los informes de las dos mediciones se conservan en `pit-reports-antes` y `pit-reports-despues`.

## 2. Resultados

| Medida | Antes | Después |
|---|---|---|
| Mutantes generados | 201 | 201 |
| Mutantes muertos (incluye timeouts) | 108 (54 %) | **144 (72 %)** |
| Supervivientes | 18 | 16 |
| Sin cobertura | 75 | 41 |
| Fuerza de las pruebas (muertos / (muertos + supervivientes)) | 86 % | **90 %** |

Por paquete:

| Paquete | Antes | Después |
|---|---|---|
| `service` | 28/35 (80 %) | 28/35 (80 %) |
| `repository` | 54/106 (51 %) | **81/106 (76 %)** |
| `model` | 26/60 (43 %) | 35/60 (58 %) |

Cobertura de líneas de las clases mutadas tras la segunda medición: **501/601 (83 %)**. La medición final ejecutó 413 pruebas (2,05 por mutante).

Nota: PIT cuenta los mutantes que provocan *timeout* como muertos. Tras la segunda medición hay 129 muertos por fallo de una prueba y 15 por timeout (antes eran 105 y 3).

## 3. Pruebas nuevas derivadas de los hallazgos

La primera medición mostró que los métodos `update`, `deleteById` y `findAll` de los repositorios no eran invocados por ninguna prueba, y que varios mutantes sobrevivían por defectos de las propias pruebas. Se añadieron **34 casos**:

| Archivo | Casos | Qué verifica |
|---|---|---|
| `TransactionCommitIntegrationTest` | 5 | Guardado, actualización y borrado de eventos y reservas, leídos desde una **segunda conexión** que solo ve lo confirmado (`commit`). |
| `RepositoryRoundTripIntegrationTest` | 29 | Para `Event`, `TicketCategory`, `Reservation` y `User`: valores literales tras guardar, `update` de cada campo, `deleteById`, `findAll` y actualización de una reserva inexistente. |
| `DatabaseFixture` (modificado) | – | Nuevo método `countSeenByAnotherConnection`. |

Todos los métodos de prueba tienen un único `assert`. Con ellas, la batería de integración queda en **109 casos**, de los cuales 16 fallan a propósito por errores conocidos (los 15 anteriores más el nuevo, ver sección 5).

**Autocrítica.** Cinco mutantes sobrevivían por un defecto de una prueba anterior mía: `eventoGuardadoSePuedeRecuperarPorId` comparaba `saved.getName()` con `loaded.getName()`. Si PIT hacía que `getName()` devolviera `""`, lo devolvía por ambos lados y la prueba pasaba igualmente. Las pruebas nuevas comparan con valores literales (por ejemplo `"Concierto"`). Del mismo modo, los 3 mutantes que eliminaban el `commit()` sobrevivían porque leer desde la misma conexión ve también los cambios sin confirmar; por eso las pruebas nuevas leen desde una segunda conexión. Tras estos cambios, los 8 mutantes han muerto.

## 4. Clasificación de los 16 supervivientes

### 4.1 Equivalentes (7): no se pueden matar

| Mutante | Justificación |
|---|---|
| Eliminar `setAutoCommit` en `EventRepository.save`, `update`, `deleteById` y en `ReservationRepository.save`, `deleteById` (5) | Si se deja el auto-commit activado, los datos se guardan igualmente, de modo que el comportamiento observable es idéntico. |
| `if` negado en `EventRepository.findAll` (línea 81) y `findEventsByTimeInterval` (línea 147) (2) | El bloque del `if` está vacío, así que negar la condición no cambia ningún resultado. |

La consideración de "equivalente" es una valoración razonada, no una demostración formal.

### 4.2 Ocultos por errores ya conocidos (5)

Sobrevivirán hasta que se corrijan los errores; no requieren pruebas nuevas.

| Mutante | Error que lo oculta |
|---|---|
| `ReservationRepository.findById` (2 mutantes, líneas 55 y 57) | Siempre devuelve vacío: issue [#COMPLETAR] |
| `ReservationService.getReservationById` | Devuelve `null` por el mismo error: issue [#COMPLETAR] |
| `UserService.updatePassword` (eliminar `setPassword`) | La contraseña nunca se guarda: issue [#COMPLETAR] |
| `EventService.getAvailableTicketsForEvent` | La única prueba que la cubre lleva `known-bug` y PIT la excluye: issue [#COMPLETAR] |

### 4.3 Reales, pendientes (4)

Todos están en `model` y corresponden a las pruebas unitarias:

- `Reservation.cancelReservation` (3 mutantes, líneas 48 y 49): suma cambiada por resta, eliminación de la llamada a `TicketCategory.updateAvailability` y retorno `false`.
- `TicketCategory.updateAvailability` (línea 44): cambio del límite de la condición.

## 5. Issues derivadas

Se abre una issue nueva, detectada al revisar con PIT los métodos `update` que no tenían cobertura:

- **`UserRepository.update` no actualiza el rol del usuario** (issue [#COMPLETAR]). La consulta `UPDATE` solo modifica `username` y `password`; el rol recibido se ignora sin error. La detecta la prueba `RepositoryRoundTripIntegrationTest.usuarioActualizadoCambiaSuRol` (esperado `ADMIN`, leído `USER`), etiquetada `known-bug`. Commit: [HASH].

Los 5 supervivientes de la sección 4.2 se vinculan a las issues ya existentes; no se han abierto issues duplicadas.

## 6. Mutantes sin cobertura (41)

| Grupo | N.º | Tratamiento |
|---|---|---|
| Llamada a `printStackTrace()` dentro de los `catch` de los repositorios | 15 | No verificables: exigirían hacer fallar la base de datos y eliminar la llamada no cambia ningún resultado observable. |
| `setNull` en `ReservationRepository.update` (línea 134) | 1 | Cubrible con una prueba que actualice una reserva sin categoría; pendiente. |
| Clases del `model` (`Event.removeTicketCategory`, `Event.getAvailableTickets`, `User` con sus listas de reservas, `TicketCategory.updatePrice`, `Reservation.generateReservationNumber`, etc.) | 21 | Corresponden a las pruebas unitarias del resto del equipo. |
| `service` (`ReservationService.cancelReservation`, `getAllReservations`, `EventService.getAvailableTicketsForEvent`) | 4 | Código tras errores conocidos; se cubrirá al corregirlos. |

## 7. Limitaciones

- Esta medición se hizo antes de incorporar las pruebas unitarias del resto del equipo. Por eso 25 mutantes sin cobertura y los 4 supervivientes de `model` siguen abiertos; con ellas, el porcentaje debería subir de forma notable.
- Las pruebas con `known-bug` están excluidas de PIT, por lo que los mutantes que solo ellas detectarían figuran como supervivientes.
- Los paquetes `api` y `util` no se mutan.
- La ruta del proyecto original contiene espacios y paréntesis, lo que dio problemas con Maven y PIT. Para evitarlo se trabajó sobre una copia en `C:\vvs`.
- Los mutantes equivalentes se han clasificado por análisis manual del código.
- PIT cuenta los *timeouts* como mutantes muertos.
