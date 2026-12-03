# Issues: borradores para GitHub y análisis de cobertura

## Antes de publicar

Los textos de abajo están separados por issue y contienen un título, las clases o métodos afectados, la tecnología de detección, el tipo de prueba y una descripción que se puede copiar en GitHub.

**Importante:** en la consulta del **2 de diciembre de 2026**, las 21 issues descritas ya estaban abiertas en el repositorio. Estos textos sirven para mejorar o completar las issues existentes; no hay que volver a crearlas como duplicados. En la copia fusionada, la prueba del issue #16 sigue fallando; las pruebas de #15 y #17–#21 pasan. También fallan tres pruebas nuevas sobre actualización de rol y contraseña. Antes de publicar, comprobar que cada hallazgo sigue presente en la rama destino y actualizar las issues existentes en lugar de abrir duplicados.

En las issues originales de ArchUnit e integración aparece `[HASH]` como marcador. Los textos propuestos identifican la regla o la prueba concreta como evidencia reproducible, alternativa que permite localizar la discrepancia sin inventar un hash.

Los comandos de detección de cada borrador se ejecutan desde `src/`, donde está el descriptor Maven. Desde la raíz del repositorio, usar `mvn -f src/pom.xml` seguido del mismo perfil, objetivo y opciones.

## Issues de Checkstyle

### Issue 1

**Título para GitHub:** `[Checkstyle] Bloques vacíos en EventRepository que pueden ocultar errores`  
**Clase/método:** `EventRepository.findAll()` y `EventRepository.findEventsByTimeInterval()`  
**Tecnología:** Checkstyle 9.3, regla `EmptyBlock` (`mvn checkstyle:checkstyle`).  
**Tipo de prueba:** análisis estático de caja blanca; no ejecuta la aplicación.

**Descripción para copiar:**

Checkstyle detecta bloques `if` vacíos en `EventRepository` al tratar el organizador de un evento. El bloque no gestiona el caso en que el organizador no existe y el flujo continúa hasta usar `Optional.get()`, lo que puede provocar `NoSuchElementException`.

**Resultado esperado:** definir un comportamiento coherente cuando falta el organizador (por ejemplo, omitir el evento o representarlo sin organizador) y eliminar el bloque vacío.

**Cómo reproducir:** ejecutar `mvn checkstyle:checkstyle` y revisar los avisos de `EmptyBlock` en `EventRepository`.

### Issue 2

**Título para GitHub:** `[Checkstyle] Campo scanner no privado en TicketReservationAPI`  
**Clase/método:** campo `TicketReservationAPI.scanner`.  
**Tecnología:** Checkstyle 9.3, regla `VisibilityModifier` (`mvn checkstyle:checkstyle`).  
**Tipo de prueba:** análisis estático de caja blanca; no ejecuta la aplicación.

**Descripción para copiar:**

El análisis señaló que el campo `scanner` de `TicketReservationAPI` no estaba encapsulado con visibilidad privada. Un campo accesible desde otras clases permite modificar el estado interno de la API sin pasar por sus métodos.

**Resultado esperado:** declarar el campo `private` y, si no se reasigna, `final`.

**Cómo reproducir:** ejecutar `mvn checkstyle:checkstyle` y buscar la infracción de `VisibilityModifier`.

**Verificación antes de publicar:** en la copia de trabajo consultada el campo ya aparece como `private final Scanner scanner`; confirmar si la corrección está en la rama destino antes de reabrir o duplicar esta issue.

### Issue 3

**Título para GitHub:** `[Checkstyle] Métodos demasiado largos o con complejidad ciclomática alta`  
**Clase/método:** `TicketReservationAPI.searchEvents()`, `makeReservation()`, `createEvent()` y `run()`; `ReservationRepository.findById()` y `findAllByUser()`.  
**Tecnología:** Checkstyle 9.3, reglas `MethodLength` y `CyclomaticComplexity` (`mvn checkstyle:checkstyle`).  
**Tipo de prueba:** análisis estático de caja blanca; no ejecuta la aplicación.

**Descripción para copiar:**

Checkstyle detecta métodos que superan los límites configurados de longitud y complejidad. Los métodos largos y con muchos caminos son más difíciles de entender, mantener y probar.

Los principales casos registrados son `TicketReservationAPI.run()` (68 líneas y complejidad ciclomática 20) y `TicketReservationAPI.makeReservation()` (62 líneas y complejidad 10). También se detectaron métodos largos en la API y en `ReservationRepository`.

**Resultado esperado:** dividir los métodos afectados en operaciones más pequeñas, con responsabilidades y nombres claros, preservando el comportamiento actual.

**Cómo reproducir:** ejecutar `mvn checkstyle:checkstyle` y revisar los avisos de `MethodLength` y `CyclomaticComplexity`.

### Issue 4

**Título para GitHub:** `[Checkstyle] Constructores del modelo con más de cinco parámetros`  
**Clase/método:** constructores de `Event` y `Reservation`.  
**Tecnología:** Checkstyle 9.3, regla `ParameterNumber` (`mvn checkstyle:checkstyle`).  
**Tipo de prueba:** análisis estático de caja blanca; no ejecuta la aplicación.

**Descripción para copiar:**

La regla `ParameterNumber`, configurada con un máximo de cinco parámetros, detecta constructores con seis parámetros en `Event` y siete en `Reservation`. Las llamadas son difíciles de leer y se pueden intercambiar argumentos del mismo tipo por error.

**Resultado esperado:** valorar agrupar los datos relacionados o utilizar un patrón Builder. Coordinar el cambio porque afecta a todas las llamadas a estos constructores.

**Cómo reproducir:** ejecutar `mvn checkstyle:checkstyle` y revisar las infracciones de `ParameterNumber`.

### Issue 5

**Título para GitHub:** `[Checkstyle] Números mágicos en repositorios y API`  
**Clase/método:** `TicketReservationAPI`, `Reservation` y repositorios JDBC (`EventRepository`, `ReservationRepository`, `TicketCategoryRepository`, `UserRepository`).  
**Tecnología:** Checkstyle 9.3, regla `MagicNumber` (`mvn checkstyle:checkstyle`).  
**Tipo de prueba:** análisis estático de caja blanca; no ejecuta la aplicación.

**Descripción para copiar:**

La regla `MagicNumber` detectó 31 números escritos directamente en el código. Los avisos incluyen opciones de menú, un valor de `Reservation` y posiciones de parámetros JDBC.

Los índices JDBC posicionales representan un falso positivo parcial de la regla; los valores de menú y de negocio sí deberían tener nombres que expliquen su significado.

**Resultado esperado:** sustituir los literales de negocio por constantes descriptivas y documentar o configurar la excepción para índices JDBC.

**Cómo reproducir:** ejecutar `mvn checkstyle:checkstyle` y revisar las infracciones de `MagicNumber`.

### Issue 6

**Título para GitHub:** `[Checkstyle] Falta Javadoc en clases y métodos públicos`  
**Clase/método:** tipos y métodos públicos, especialmente `Event`, `User`, `TicketCategory`, `Reservation` y los servicios.  
**Tecnología:** Checkstyle 9.3, reglas `MissingJavadocType` y `MissingJavadocMethod` (`mvn checkstyle:checkstyle`).  
**Tipo de prueba:** análisis estático de caja blanca; no ejecuta la aplicación.

**Descripción para copiar:**

Checkstyle detecta documentación Javadoc ausente en clases y métodos públicos. Sin documentación no queda claro el contrato de cada operación, sus parámetros, su resultado ni las excepciones que puede lanzar. Esto también dificulta diseñar pruebas de caja negra basadas en el comportamiento esperado.

**Resultado esperado:** documentar las APIs públicas, dando prioridad a servicios e interfaces de repositorio, con descripción y etiquetas `@param`, `@return` y `@throws` cuando correspondan.

**Cómo reproducir:** ejecutar `mvn checkstyle:checkstyle` y revisar las infracciones de `MissingJavadocType` y `MissingJavadocMethod`.

### Issue 7

**Título para GitHub:** `[Checkstyle] La regla System.out/err marca la interfaz de consola`  
**Clase/método:** llamadas de salida estándar en `TicketReservationAPI`.  
**Tecnología:** Checkstyle 9.3, regla personalizada `RegexpSingleline` (`mvn checkstyle:checkstyle`).  
**Tipo de prueba:** análisis estático de caja blanca; no ejecuta la aplicación.

**Descripción para copiar:**

La regla personalizada detecta 90 usos de `System.out`/`System.err`, todos en `TicketReservationAPI`. Esta clase es la interfaz de consola de la aplicación, por lo que imprimir mensajes es parte de su responsabilidad; el resultado es un falso positivo parcial, no necesariamente un defecto funcional.

**Resultado esperado:** ajustar la regla para excluir la clase de consola o documentar explícitamente esa excepción, manteniendo la prohibición de impresiones directas en las demás capas.

**Cómo reproducir:** ejecutar `mvn checkstyle:checkstyle` y revisar los avisos de `RegexpSingleline`.

### Issue 8

**Título para GitHub:** `[Checkstyle] Archivos sin salto de línea al final`  
**Clase/método:** archivos `Event.java`, `EventType.java`, `Reservation.java`, `TicketCategory.java`, `User.java`, `EventService.java`, `ReservationService.java`, `UserService.java` y `TicketReservationSystem.java`.  
**Tecnología:** Checkstyle 9.3, regla `NewlineAtEndOfFile` (`mvn checkstyle:checkstyle`).  
**Tipo de prueba:** análisis estático de formato; no ejecuta la aplicación.

**Descripción para copiar:**

El análisis detectó nueve archivos sin un salto de línea al final. Esto causa diferencias innecesarias en diffs y no sigue el formato esperado para archivos de texto.

**Resultado esperado:** añadir un salto de línea final en cada archivo afectado.

**Cómo reproducir:** ejecutar `mvn checkstyle:checkstyle` y revisar las infracciones de `NewlineAtEndOfFile`.

### Issue 9

**Título para GitHub:** `[Checkstyle] Imports con .* dificultan conocer las dependencias`  
**Clase/método:** imports de `TicketReservationAPI`, `ReservationRepository`, `EventRepository` y `UserRepository`.  
**Tecnología:** Checkstyle 9.3, regla `AvoidStarImport` (`mvn checkstyle:checkstyle`).  
**Tipo de prueba:** análisis estático de caja blanca; no ejecuta la aplicación.

**Descripción para copiar:**

Checkstyle detecta cinco imports con comodín (`.*`). Estos imports ocultan qué tipos utiliza cada clase y pueden dificultar la revisión de dependencias.

**Resultado esperado:** reemplazar cada import con comodín por imports explícitos de los tipos utilizados.

**Cómo reproducir:** ejecutar `mvn checkstyle:checkstyle` y revisar las infracciones de `AvoidStarImport`.

### Issue 10

**Título para GitHub:** `[Checkstyle] Clases de utilidad con constructor público`  
**Clase/método:** `TicketReservationSystem` y `DatabaseConnection`.  
**Tecnología:** Checkstyle 9.3, regla `HideUtilityClassConstructor` (`mvn checkstyle:checkstyle`).  
**Tipo de prueba:** análisis estático de caja blanca; no ejecuta la aplicación.

**Descripción para copiar:**

La regla detecta dos clases compuestas únicamente por miembros estáticos que pueden instanciarse mediante un constructor público o implícito. Crear instancias de estas clases no aporta valor y puede confundir su uso.

**Resultado esperado:** añadir un constructor privado explícito en cada clase de utilidad.

**Cómo reproducir:** ejecutar `mvn checkstyle:checkstyle` y revisar las infracciones de `HideUtilityClassConstructor`.

## Issues de arquitectura (ArchUnit)

### Issue 11

**Título para GitHub:** `[ArchUnit] Los repositorios imprimen excepciones con printStackTrace()`  
**Clase/método:** métodos de `EventRepository`, `ReservationRepository`, `TicketCategoryRepository` y `UserRepository` que llaman a `printStackTrace()`.  
**Tecnología:** búsqueda estática de código con `rg` sobre las clases de repositorio (`rg -n "printStackTrace" src/com/ticketsystem/repository`).  
**Tipo de prueba:** inspección estática de caja blanca; no es una prueba dinámica. La regla ArchUnit `ningunaClaseFueraDeApiUsaStandardStreams` no detecta estas llamadas en la ejecución actual.

**Descripción para copiar:**

La inspección del código detecta llamadas a `SQLException.printStackTrace()` en repositorios. Imprimir la excepción y continuar puede ocultar un fallo de persistencia al llamador, que no puede reaccionar al error ni informar de él de forma controlada.

**Resultado esperado:** propagar la excepción con un tipo apropiado o registrarla mediante el mecanismo de logging del proyecto. No silenciar el error.

**Cómo reproducir:** desde la raíz, ejecutar `rg -n "printStackTrace" src/com/ticketsystem/repository`. La regla ArchUnit de flujos estándar excluye la API y pasa, pero no detecta estas llamadas indirectas.

### Issue 12

**Título para GitHub:** `[ArchUnit] Se lanzan excepciones genéricas RuntimeException`  
**Clase/método:** `TicketReservationAPI` y métodos de `EventRepository`, `ReservationRepository`, `TicketCategoryRepository` y `UserRepository` que lanzan `RuntimeException`.  
**Tecnología:** ArchUnit 1.3.0 con JUnit 5; regla `ningunaClaseLanzaExcepcionesGenericas`; `mvn -Parchitecture-audit test`.  
**Tipo de prueba:** prueba arquitectónica estructural, de caja blanca.

**Descripción para copiar:**

La regla detecta el lanzamiento de `RuntimeException` genérica. Este tipo no identifica la causa del fallo y obliga a los llamadores a capturar una excepción demasiado amplia, dificultando el tratamiento de errores y las pruebas.

**Resultado esperado:** utilizar excepciones específicas o definir una excepción del dominio/repositorio, conservando la causa original.

**Cómo reproducir:** ejecutar `mvn -Parchitecture-audit test` y revisar `ningunaClaseLanzaExcepcionesGenericas`.

### Issue 13

**Título para GitHub:** `[ArchUnit] Los servicios dependen de implementaciones concretas de repositorio`  
**Clase/método:** campos y constructores de `EventService`, `ReservationService` y `UserService`.  
**Tecnología:** ArchUnit 1.3.0 con JUnit 5; regla `serviceSoloUsaInterfacesDeRepository`; `mvn -Parchitecture-audit test`.  
**Tipo de prueba:** prueba arquitectónica estructural, de caja blanca.

**Descripción para copiar:**

Los servicios dependen de clases concretas de repositorio JDBC, aunque existen interfaces `I*Repository`. Esto acopla la lógica de negocio a la persistencia y dificulta sustituir las implementaciones por dobles de prueba.

**Resultado esperado:** tipar los campos y parámetros de los servicios con las interfaces de repositorio correspondientes e inyectar las implementaciones.

**Cómo reproducir:** ejecutar `mvn -Parchitecture-audit test` y revisar `serviceSoloUsaInterfacesDeRepository`.

### Issue 14

**Título para GitHub:** `[ArchUnit] La capa API accede directamente a repositorios`  
**Clase/método:** `TicketReservationAPI`, especialmente operaciones de consulta y creación de categorías; cableado de repositorios en el constructor.  
**Tecnología:** ArchUnit 1.3.0 con JUnit 5; regla `apiNoAccedeDirectamenteARepository`; `mvn -Parchitecture-audit test`.  
**Tipo de prueba:** prueba arquitectónica estructural, de caja blanca.

**Descripción para copiar:**

La API accede directamente a `TicketCategoryRepository` para consultar categorías y guardarlas. Esto salta la capa de servicios y sitúa lógica de negocio/persistencia en la interfaz de usuario. La creación de repositorios en el constructor puede ser cableado inicial; el problema principal son las llamadas desde las operaciones de la API.

**Resultado esperado:** mover esas operaciones a un servicio de categorías y hacer que la API use el servicio.

**Cómo reproducir:** ejecutar `mvn -Parchitecture-audit test` y revisar `apiNoAccedeDirectamenteARepository`.

## Bugs funcionales detectados con pruebas de integración

Las siguientes pruebas usan JUnit 5, servicios y repositorios reales y una base H2. Son pruebas funcionales de integración; contrastan el resultado observable con el comportamiento esperado.

### Issue 15

**Título para GitHub:** `ReservationRepository.findById devuelve vacío por una columna no seleccionada`  
**Clase/método:** `ReservationRepository.findById()`; afecta a `ReservationService.getReservationById()` y a la cancelación.  
**Tecnología:** JUnit 5, H2 2.3.232 y Maven Surefire; `mvn -Dtest="*IntegrationTest" test`.  
**Tipo de prueba:** prueba de integración funcional, caja negra a nivel de servicio/repositorio.

**Descripción para copiar:**

`findById()` intenta leer `available_tickets`, pero la consulta SQL no incluye esa columna. La lectura produce una `SQLException`; el método devuelve `Optional.empty()` y la reserva parece inexistente. Esto impide recuperar una reserva y hace que la cancelación no actualice su estado ni devuelva las entradas.

**Pruebas que lo reproducen:**
- `ReservationCreationIntegrationTest.reservaCreadaSePuedeRecuperarPorSuIdentificador`
- `ReservationCancellationIntegrationTest.cancelarReservaDevuelveLasEntradas`
- `ReservationCancellationIntegrationTest.cancelarReservaCambiaSuEstadoACancelled`
- `ReservationCancellationIntegrationTest.cancelarDosVecesNoDevuelveEntradasDeMas`

**Resultado esperado:** recuperar la reserva persistida con sus datos de categoría, devolver entradas al cancelar y cambiar su estado a `CANCELLED`.

**Resultado observado al detectar el bug:** la reserva no se recuperaba; la cancelación no actualizaba los datos esperados.

### Issue 16

**Título para GitHub:** `ReservationRepository.findAll devuelve siempre una lista vacía`  
**Clase/método:** `ReservationRepository.findAll()` y `ReservationService.getAllReservations()`.  
**Tecnología:** JUnit 5 y H2; `mvn -Dtest="*IntegrationTest" test`.  
**Tipo de prueba:** prueba de integración funcional, caja negra a nivel de servicio/repositorio.

**Descripción para copiar:**

`ReservationRepository.findAll()` devuelve una lista vacía sin consultar la base de datos. Por ello, `ReservationService.getAllReservations()` no informa de las reservas que ya se guardaron.

**Prueba que lo detecta:** `ReservationCreationIntegrationTest.todasLasReservasIncluyenLaReservaCreada`.

**Resultado esperado:** después de crear y guardar una reserva, la consulta de todas las reservas debe incluirla.

**Estado tras integrar `main`:** la prueba sigue fallando; `getAllReservations()` devuelve 0 en lugar de 1. No cerrar esta issue hasta corregir e integrar el comportamiento.

### Issue 17

**Título para GitHub:** `Event reconstruido desde la base de datos tiene categories sin inicializar`  
**Clase/método:** constructor de seis parámetros `Event(UUID, String, LocalDateTime, String, EventType, User)`.  
**Tecnología:** JUnit 5 y H2; `mvn -Dtest="*IntegrationTest" test`.  
**Tipo de prueba:** prueba de integración funcional, caja negra del ciclo persistencia-recuperación.

**Descripción para copiar:**

El constructor usado para reconstruir un `Event` desde la base de datos no inicializaba `categories`. Al llamar a `addTicketCategory()`, `getCategories()` o `getAvailableTickets()` sobre el evento recuperado se producía `NullPointerException`.

**Prueba que lo detecta:** `EventPersistenceIntegrationTest.eventoRecuperadoDeLaBaseDeDatosPermiteAnadirCategorias`.

**Resultado esperado:** un evento recuperado debe tener una lista de categorías válida, aunque esté vacía, y permitir añadir categorías sin lanzar excepciones.

**Verificación antes de publicar:** en la copia de trabajo consultada el constructor ya inicializa la lista y la prueba de regresión pasa. Comprobar si la solución ya está integrada antes de abrir o reabrir esta issue.

### Issue 18

**Título para GitHub:** `EventService.getAvailableTicketsForEvent no devuelve categorías persistidas`  
**Clase/método:** `EventService.getAvailableTicketsForEvent()` y la carga de categorías en repositorio/servicio.  
**Tecnología:** JUnit 5 y H2; `mvn -Dtest="*IntegrationTest" test`.  
**Tipo de prueba:** prueba de integración funcional, caja negra a nivel de servicio.

**Descripción para copiar:**

Al consultar las entradas disponibles de un evento persistido, `getAvailableTicketsForEvent()` obtiene el evento y consulta sus categorías en una lista que no está cargada desde la base de datos. El resultado queda vacío aunque el evento tenga categorías disponibles.

**Prueba que lo detecta:** `EventServiceIntegrationTest.entradasDisponiblesDeEventoConCategoriaDevuelveLaCategoria`.

**Resultado esperado:** devolver las categorías disponibles asociadas al evento persistido, cargándolas desde el repositorio de categorías o consultándolas directamente en el servicio.

### Issue 19

**Título para GitHub:** `EventRepository.findAll falla si no existe el organizador`  
**Clase/método:** `EventRepository.findAll()`; el issue también señala la ruta equivalente de `findEventsByTimeInterval()`.  
**Tecnología:** JUnit 5 y H2; `mvn -Dtest="*IntegrationTest" test`.  
**Tipo de prueba:** prueba de integración funcional, caja negra de persistencia.

**Descripción para copiar:**

Al reconstruir eventos, el repositorio obtiene el organizador mediante un `Optional`. Cuando el usuario organizador ya no existe, el código intenta usar `Optional.get()` y lanza `NoSuchElementException`, interrumpiendo la consulta.

**Prueba que lo detecta:** `EventPersistenceIntegrationTest.findAllNoFallaSiElOrganizadorFueEliminado`.

**Resultado esperado:** `findAll()` debe aplicar un criterio definido y coherente ante un organizador inexistente (por ejemplo, omitir ese evento o devolverlo sin organizador), sin fallar toda la consulta.

### Issue 20

**Título para GitHub:** `ReservationService.createReservation acepta una categoría de otro evento`  
**Clase/método:** `ReservationService.createReservation()` y recuperación de categorías en `TicketCategoryRepository`.  
**Tecnología:** JUnit 5 y H2; `mvn -Dtest="*IntegrationTest" test`.  
**Tipo de prueba:** prueba de integración funcional, caja negra del flujo de reserva.

**Descripción para copiar:**

`createReservation()` comprueba que el evento y la categoría existan, pero no verifica que la categoría pertenezca al evento solicitado. Así se puede persistir una reserva con un evento y una categoría que pertenecen a eventos distintos.

**Prueba que lo detecta:** `ReservationCreationIntegrationTest.reservaConCategoriaDeOtroEventoSeRechaza`.

**Resultado esperado:** rechazar la reserva con `IllegalArgumentException` si la categoría no pertenece al evento indicado. El repositorio debe recuperar la relación con el evento para permitir esa validación.

### Issue 21

**Título para GitHub:** `El descuento de entradas tras una reserva no queda confirmado en la base de datos`  
**Clase/método:** `TicketCategoryRepository.update()` llamado desde `ReservationService.createReservation()`.  
**Tecnología:** JUnit 5 y H2 con una segunda conexión de lectura; `mvn -Dtest="*IntegrationTest" test`.  
**Tipo de prueba:** prueba de integración funcional, caja negra con comprobación transaccional.

**Descripción para copiar:**

Al crear una reserva se guarda la reserva y después se actualiza la cantidad de entradas disponibles. La actualización de la categoría no confirma la transacción; por eso otra conexión sigue leyendo la cantidad anterior.

**Prueba que lo detecta:** `ReservationCreationIntegrationTest.descuentoDeEntradasQuedaConfirmadoEnLaBaseDeDatos`.

**Resultado esperado:** después de reservar tres entradas de una categoría con diez disponibles, otra conexión debe leer siete entradas disponibles. La gestión de transacciones debe confirmar la actualización o centralizar el `commit` en una única capa.

**Nota:** el efecto en producción depende de la gestión y compartición de conexiones; la prueba con H2 confirma el comportamiento dentro del fixture de integración.

## Resumen de issues y bugs

En el inventario consultado hay **21 issues abiertas**: #1–#10 son hallazgos de Checkstyle, #11 es una inspección estática de manejo de excepciones, #12–#14 son hallazgos arquitectónicos de ArchUnit y #15–#21 son bugs funcionales detectados mediante pruebas de integración. Los siete bugs funcionales afectan a persistencia, reservas, consistencia de datos y disponibilidad, una cantidad significativa para un proyecto de alrededor de 20 clases de producción. Los hallazgos de estilo y arquitectura se contabilizan aparte y no se presentan como bugs de comportamiento.

La integración de `main` añadió además pruebas fallidas para la actualización del rol y la contraseña de un usuario. Deben revisarse y registrarse en issues separadas, ya que corresponden a comportamientos distintos de los issues #15–#21.

## Verificación tras el merge

La ejecución completa `mvn -f src/pom.xml clean verify` ejecutó **153 pruebas** y terminó con **4 fallos conocidos** (sin errores de compilación). Fallaron:

- `ReservationCreationIntegrationTest.todasLasReservasIncluyenLaReservaCreada` (issue #16).
- `RepositoryRoundTripIntegrationTest.usuarioActualizadoCambiaSuRol`.
- `UserServiceIntegrationTest.laContrasenaAntiguaYaNoPermiteIniciarSesion`.
- `UserServiceIntegrationTest.laNuevaContrasenaPermiteIniciarSesion`.

Las cuatro pruebas tienen la etiqueta `known-bug`; se mantienen activas en la ejecución completa para que los defectos no queden ocultos.

## Análisis de cobertura

**Ejecución de cobertura:** `mvn -f src/pom.xml -DexcludedGroups=known-bug clean verify`  
**Resultado:** `BUILD SUCCESS`; 137 pruebas ejecutadas, sin fallos, errores ni omisiones. La ejecución completa se documenta arriba; aquí se excluyen temporalmente las pruebas etiquetadas `known-bug` solo para generar cobertura del resto de la suite.  
**Herramienta:** JaCoCo 0.8.13, configurado en `src/pom.xml`. El informe generado está en `src/target/site/jacoco/`.

| Métrica JaCoCo | Cubiertos | Total | Cobertura |
|---|---:|---:|---:|
| Instrucciones | 3.021 | 3.113 | 97,04 % |
| Líneas | 861 | 880 | 97,84 % |
| Ramas | 144 | 156 | 92,31 % |
| Métodos | 129 | 134 | 96,27 % |
| Complejidad | 199 | 216 | 92,13 % |

No se alcanzó el 100 %. Las **19 líneas no cubiertas** se concentran en tres clases:

- `DatabaseConnection`: 2 líneas; apertura de una conexión PostgreSQL real. Las pruebas funcionales usan H2 y no dependen de un servidor PostgreSQL local ni de sus credenciales.
- `TicketReservationSystem`: 4 líneas; método de arranque que crea la API y entra en el bucle interactivo de consola. Es un punto de entrada, no lógica de negocio.
- `TicketReservationAPI`: 13 líneas; caminos restantes de interacción por consola, incluidos algunos estados y entradas alternativas. La clase sí tiene cobertura (245 líneas cubiertas), pero no se recorren todas las combinaciones posibles.

La cobertura inferior al 100 % queda justificada por la conexión externa y por caminos del lanzador y de la interfaz interactiva que no son necesarios para comprobar la lógica central. Estas clases no se excluyeron del informe JaCoCo. La cobertura de ramas, 92,31 %, es menor que la de líneas y deja riesgo residual en alternativas de entrada y flujo de consola. Para elevarla se pueden añadir pruebas con entradas simuladas y una estrategia controlada para probar la conexión, sin depender de servicios externos.

Las pruebas ArchUnit se ejecutan separadamente mediante `mvn -f src/pom.xml -Parchitecture-audit test` y están excluidas del `mvn -f src/pom.xml clean verify` normal. Por tanto, las cifras JaCoCo representan la cobertura de las pruebas normales de la aplicación, no el resultado de las reglas arquitectónicas.
