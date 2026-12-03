# Pruebas de integración funcionales (caja negra)

**Técnica:** pruebas de integración, dinámicas, funcionales, de caja negra.
**Herramientas:** JUnit 5 (5.11.4, con pruebas parametrizadas) y H2 2.3.232 como base de datos en memoria, ejecutados con Maven (Surefire 3.5.2) y Java 21.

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

El proyecto usa PostgreSQL (`DatabaseConnection`) y se usa **H2 en memoria en modo PostgreSQL**, que arranca solo con `mvn test`. Los repositorios reciben la `Connection` por el constructor, así que se les pasa una conexión H2 **sin modificar el código del proyecto**.

`DatabaseFixture` (clase de apoyo):

- Crea una base de datos H2 nueva y aislada para cada prueba.
- Crea las cuatro tablas: `users`, `events`, `ticket_categories` y `reservations`.
- Monta los repositorios y servicios reales sobre esa conexión.
- Ofrece métodos para preparar datos (`createUser`, `createEvent`, `createCategory`) y una lectura desde una **segunda conexión**, que solo ve cambios confirmados (commit).

Dependencia en `src/pom.xml` (ámbito `test`): `com.h2database:h2:2.3.232`.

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

**109 pruebas de integración ejecutadas: 105 pasan y 4 detectan defectos** (sin errores de ejecución). Los cuatro casos fallidos están marcados `@Tag("known-bug")` y se mantienen activos para hacer visibles las discrepancias.

| Prueba que falla | Resultado |
|---|---|---|
| `todasLasReservasIncluyenLaReservaCreada` | esperado 1, obtenido 0 |
| `usuarioActualizadoCambiaSuRol` | esperado `ADMIN`, obtenido `USER` |
| `laContrasenaAntiguaYaNoPermiteIniciarSesion` | la contraseña anterior todavía permite iniciar sesión |
| `laNuevaContrasenaPermiteIniciarSesion` | la contraseña nueva no permite iniciar sesión |

## 6. Defectos históricos y estado en la copia fusionada

La tabla conserva los defectos encontrados en la revisión original y diferencia los que aún fallan en la copia fusionada de los que ya pasan su prueba de regresión. Las issues existentes deben actualizarse después de integrar las correcciones.

| Defecto | Clase | Consecuencia | Estado tras el merge |
|---|---|---|---|
| `findById` no seleccionaba todas las columnas necesarias | `ReservationRepository` | No se podía recuperar ni cancelar la reserva | Prueba de regresión pasa |
| `findAll` no consulta la tabla | `ReservationRepository` | `getAllReservations` devuelve una lista vacía | **Sigue fallando** (#16) |
| El constructor usado por el repositorio no inicializaba `categories` | `Event` | `NullPointerException` al añadir o consultar categorías | Prueba de regresión pasa |
| El servicio no cargaba las categorías del evento | `EventService` / `TicketCategoryRepository` | `getAvailableTicketsForEvent` no devolvía categorías persistidas | Prueba de regresión pasa |
| Acceso a `organizerOpt.get()` cuando falta el organizador | `EventRepository` | `findAll` fallaba si faltaba el organizador | Prueba de regresión pasa |
| No se validaba que la categoría perteneciera al evento | `ReservationService` | Se podían guardar reservas incoherentes | Prueba de regresión pasa |
| `update` de categorías no confirmaba el `commit` | `TicketCategoryRepository` | El descuento no era visible desde otra conexión | Prueba de regresión pasa |
| La actualización no persiste el rol | `UserRepository` / `UserService` | El rol leído después de actualizar conserva el valor anterior | **Sigue fallando; issue por registrar** |
| La actualización de contraseña no persiste el nuevo valor | `UserRepository` / `UserService` | La contraseña anterior sigue autenticando y la nueva no | **Sigue fallando; issue por registrar** |

## 7. Análisis

- **Los defectos solo aparecen al integrar.** Las pruebas ejercitan servicios y repositorios reales sobre H2. En la copia fusionada, los casos de recuperación de reservas, categorías y confirmación de transacciones pasan; el listado global y las actualizaciones de usuario siguen fallando.
- **Relación con las otras herramientas.** Los bloques vacíos que Checkstyle señaló como problema de estilo (issue #1) son aquí un fallo real que lanza una excepción. El uso de `printStackTrace()` que ArchUnit detectó explica por qué varios errores de los repositorios pasan desapercibidos.

## 8. Conclusiones

La suite actual detecta tres problemas de comportamiento en cuatro pruebas fallidas: el listado global de reservas y las actualizaciones de rol y contraseña. Los demás escenarios de integración pasan en la copia fusionada. Las pruebas `known-bug` permanecen activas para que estas discrepancias no queden ocultas y deben corregirse y vincularse a issues específicas.
