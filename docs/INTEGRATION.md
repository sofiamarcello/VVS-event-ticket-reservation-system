# Pruebas de integración funcionales (caja negra)

**Técnica:** pruebas de integración, dinámicas, funcionales, de caja negra.
**Herramientas:** JUnit 5 (5.10.2, con pruebas parametrizadas) y H2 2.2.224 como base de datos en memoria, ejecutados con Maven (Surefire 3.2.5) y Java 21.
**Fecha de ejecución:** 30 de noviembre de 2026.

## 1. Objetivo

Comprobar que las clases del sistema de reservas de entradas funcionan correctamente **cuando cooperan entre sí**, y no solo por separado: servicios (`EventService`, `ReservationService`) con repositorios reales (`EventRepository`, `UserRepository`, `TicketCategoryRepository`, `ReservationRepository`) y una base de datos. Las pruebas usan únicamente la API pública de las clases (se dan entradas y se comprueban salidas), sin inspeccionar su estructura interna.

## 2. Ubicación y organización de los tests

Los tests están en la carpeta `test`, al lado de `src`, en el paquete `com.ticketsystem.integration`. Se dividen por funcionalidad:

```
test/com/ticketsystem/integration/
  DatabaseFixture.java                          soporte (no es una prueba)
  ReservationCreationIntegrationTest.java       creación de reservas
  ReservationCancellationIntegrationTest.java   cancelación de reservas
  EventPersistenceIntegrationTest.java          eventos, usuarios y categorías con los repositorios
  EventServiceIntegrationTest.java              EventService sobre repositorios reales
```

Cada prueba comprueba un único aspecto (un solo assert o un solo `assertThrows` / `assertDoesNotThrow`).

## 3. Configuración

El proyecto usa PostgreSQL (`DatabaseConnection`), pero las pruebas no pueden exigir que cada persona tenga un servidor instalado. Se usa **H2 en memoria en modo PostgreSQL**, que arranca solo con `mvn test`. Los repositorios reciben la `Connection` por el constructor, así que se les pasa una conexión H2 **sin modificar el código del proyecto**.

`DatabaseFixture` (clase de apoyo):

- Crea una base de datos H2 nueva y aislada para cada prueba.
- Crea las cuatro tablas: `users`, `events`, `ticket_categories` y `reservations`.
- Monta los repositorios y servicios reales sobre esa conexión.
- Ofrece métodos para preparar datos (`createUser`, `createEvent`, `createCategory`) y una lectura desde una **segunda conexión**, que solo ve cambios confirmados (commit).

Dependencia añadida a `src/pom.xml` (ámbito `test`): `com.h2database:h2:2.2.224`.

Para ejecutar solo estas pruebas:

```
cd src
mvn clean test -Dtest="*IntegrationTest"
```

## 4. Escenarios y selección de datos

Los datos de entrada no se eligen al azar: se usan **particiones equivalentes** y **valores límite**.

### Creación de reservas (`ReservationCreationIntegrationTest`)

Base: una categoría con 10 entradas disponibles.

| Escenario | Datos | Resultado esperado |
|---|---|---|
| Reserva válida | cantidad 1, 5 y 10 (mínimo, intermedio, máximo disponible) | Las entradas disponibles bajan en esa cantidad |
| Más entradas de las disponibles | 11 (límite superior + 1) y 100 | `IllegalArgumentException` |
| Cantidad no positiva | 0 y -1 (límite inferior y por debajo) | `IllegalArgumentException` |
| Estado de la reserva | reserva recién creada | Estado `CONFIRMED` |
| Reservas de un usuario | tras crear una reserva | Aparece en las reservas del usuario |
| Recuperar por identificador | reserva recién creada | Se recupera con `getReservationById` |
| Listado completo | tras crear una reserva | Aparece en `getAllReservations` |
| Evento inexistente | UUID aleatorio | `IllegalArgumentException` |
| Categoría inexistente | UUID aleatorio | `IllegalArgumentException` |
| Categoría de otro evento | categoría del evento A con el id del evento B | `IllegalArgumentException` |
| Persistencia del descuento | reservar 3 de 10 | Otra conexión lee 7 entradas |

### Cancelación de reservas (`ReservationCancellationIntegrationTest`)

Base: reserva de 3 entradas sobre una categoría de 10.

| Escenario | Resultado esperado |
|---|---|
| Cancelar una reserva | Las entradas disponibles vuelven a 10 |
| Cancelar dos veces la misma reserva | Siguen siendo 10, sin devolver entradas de más |
| Cambio de estado | La reserva pasa a `CANCELLED` |
| Cancelar una reserva inexistente | No lanza excepción |

### Persistencia de eventos (`EventPersistenceIntegrationTest`)

| Escenario | Datos | Resultado esperado |
|---|---|---|
| Guardar y recuperar un evento | un evento | Se recupera con el mismo nombre |
| Tipo de evento | `CONCERT`, `SPORTS`, `THEATRE` (todos los valores del enumerado) | Se conserva el tipo |
| Organizador | evento con organizador | Se recupera el mismo organizador |
| Listado completo | 2 eventos | `findAll` devuelve 2 |
| Organizador eliminado | evento cuyo organizador se borra | `findAll` no lanza excepción |
| Búsqueda por intervalo `[B, B+10 h]` | desplazamientos -1, 0, 5, 10 y 11 horas | 0, 1, 1, 1 y 0 eventos (límites incluidos) |
| Añadir categoría a un evento leído de la BD | evento recuperado | No lanza excepción |
| Eventos por organizador | 2 organizadores, 1 evento cada uno | Solo el del organizador pedido |
| Categorías por evento | 2 categorías en A, 1 en B | `findAllByEvent(A)` devuelve 2 |

### EventService (`EventServiceIntegrationTest`)

| Escenario | Resultado esperado |
|---|---|
| Añadir y recuperar un evento | Se recupera con el mismo nombre |
| Evento inexistente | `getEventById` devuelve `null` |
| Eliminar un evento | Ya no se puede recuperar |
| Listado completo y por organizador | Cantidades correctas |
| Búsqueda por intervalo | Devuelve el evento interior |
| Entradas disponibles de un evento inexistente | Lista vacía |
| Entradas disponibles de un evento con una categoría | Devuelve 1 categoría |

## 5. Resultados

**42 pruebas ejecutadas: 32 pasan y 10 detectan defectos** (9 fallos y 1 error). Los fallos no son errores de las pruebas, sino discrepancias reales del código. Las pruebas no se han modificado para que pasen.

| Prueba que falla | Resultado | Issue |
|---|---|---|
| `reservaCreadaSePuedeRecuperarPorSuIdentificador` | `null` en lugar de la reserva | #[N] |
| `cancelarReservaDevuelveLasEntradas` | esperado 10, obtenido 7 | #[N] |
| `cancelarReservaCambiaSuEstadoACancelled` | esperado `CANCELLED`, obtenido `CONFIRMED` | #[N] |
| `cancelarDosVecesNoDevuelveEntradasDeMas` | esperado 10, obtenido 7 | #[N] |
| `todasLasReservasIncluyenLaReservaCreada` | lista vacía | #[N] |
| `eventoRecuperadoDeLaBaseDeDatosPermiteAnadirCategorias` | `NullPointerException` | #[N] |
| `entradasDisponiblesDeEventoConCategoriaDevuelveLaCategoria` | `NullPointerException` (error) | #[N] |
| `findAllNoFallaSiElOrganizadorFueEliminado` | `NoSuchElementException` | #[N] |
| `reservaConCategoriaDeOtroEventoSeRechaza` | no se lanzó ninguna excepción | #[N] |
| `descuentoDeEntradasQuedaConfirmadoEnLaBaseDeDatos` | esperado 7, leído 10 | #[N] |

Cada issue cita el commit en el que se incorporaron las pruebas: `[HASH]`.

## 6. Defectos encontrados

| Defecto | Clase | Consecuencia |
|---|---|---|
| `findById` selecciona columnas incompletas, falla y devuelve siempre vacío | `ReservationRepository` | `getReservationById` es siempre `null` y **`cancelReservation` nunca cancela nada** |
| `findAll` devuelve siempre `List.of()` | `ReservationRepository` | `getAllReservations` nunca devuelve reservas |
| El constructor usado por el repositorio no inicializa `categories` | `Event` | `NullPointerException` al añadir o consultar categorías de cualquier evento leído de la BD |
| El repositorio no carga las categorías del evento | `EventRepository` / `EventService` | `getAvailableTicketsForEvent` no es utilizable |
| Bloque `if` vacío antes de `organizerOpt.get()` | `EventRepository` | `findAll` falla si falta el organizador |
| No se valida que la categoría pertenezca al evento | `ReservationService` | Se pueden guardar reservas incoherentes |
| `update` de categorías sin `commit` | `TicketCategoryRepository` | El descuento de entradas no queda confirmado en la BD |

## 7. Análisis

- **Hay una funcionalidad completa rota:** la cancelación de reservas. No es un error puntual: `findById` falla en silencio (captura la excepción y devuelve vacío) y `cancelReservation` sale sin hacer nada cuando no encuentra la reserva. El usuario no recibe ningún aviso.
- **Los defectos solo aparecen al integrar.** Los objetos `Event` y `TicketCategory` funcionan al crearse en memoria, pero fallan al reconstruirse desde la base de datos. Una prueba de unidad de `Event` con el constructor público no los detectaría; las pruebas de integración sí.
- **Relación con las otras herramientas.** Los bloques vacíos que Checkstyle señaló como problema de estilo (issue #1) son aquí un fallo real que lanza una excepción. El uso de `printStackTrace()` que ArchUnit detectó (issue #[N]) explica por qué varios errores de los repositorios pasan desapercibidos.
- **Las pruebas fallan por una sola causa** en la mayoría de los casos: tres de las cuatro pruebas de cancelación dependen del mismo defecto en `findById`. Cuando se corrija, es posible que aparezcan fallos distintos que hoy quedan ocultos.

## 8. Limitaciones

- **H2 no es PostgreSQL.** Se usa el modo de compatibilidad, pero un comportamiento observado en H2 podría diferir ligeramente en PostgreSQL. En particular, la prueba de persistencia del descuento demuestra el problema con una conexión compartida; que se pierdan datos en la aplicación real depende de cómo `TicketReservationAPI` comparte y cierra la conexión, y no se ha verificado contra un servidor PostgreSQL.
- **El esquema está deducido** de las consultas SQL de los repositorios, porque el proyecto no incluye un script. Los tipos de columna son una aproximación y no se han definido claves foráneas ni restricciones únicas.
- **`DatabaseConnection` no se prueba**: necesita un servidor PostgreSQL activo. Se tendrá en cuenta al justificar la cobertura.
- No se han probado `UserService` ni `TicketReservationAPI` (interfaz de consola).

## 9. Conclusiones

Las pruebas de integración han encontrado 7 defectos distintos en 10 pruebas fallidas. El más grave es que la cancelación de reservas no funciona, porque su causa está en la capa de repositorios y los servicios no la compensan. El resto de escenarios (reservas válidas, validación de cantidades, búsquedas por intervalo y persistencia de eventos) funcionan correctamente. Las correcciones no se han aplicado: quedan registradas como issues para decidir en equipo.
