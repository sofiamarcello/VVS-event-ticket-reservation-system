# Pruebas de integración estructurales con ArchUnit

**Técnica:** pruebas de integración, dinámicas, estructurales, de caja blanca.
**Herramienta:** [ArchUnit](https://www.archunit.org/) 1.3.0 sobre JUnit 5 (5.11.4), ejecutado con Maven (Surefire 3.5.2) y Java 21.
**Fecha de ejecución:** 3 de diciembre de 2026.

## 1. Objetivo

Comprobar de forma automática que la estructura del código respeta la arquitectura en capas del sistema de reservas de entradas: `model`, `repository`, `service` y `api`. ArchUnit analiza las clases compiladas y verifica reglas sobre dependencias, nombres y buenas prácticas. Cada regla es una prueba independiente.

## 2. Ubicación y organización de los tests

Los tests están en la carpeta `test`, al lado de `src`, y se dividen en tres archivos según el aspecto estructural que comprueban:

```
test/com/ticketsystem/architecture/
  LayerDependencyArchTest.java      dependencias entre capas
  NamingConventionArchTest.java     nombres y ubicación de las clases
  CodingRulesArchTest.java          reglas generales de código y ciclos
```

Cada regla se declara como un `@ArchTest` y comprueba un único aspecto (un solo assert por prueba). Los tests importan las clases de `com.ticketsystem` excluyendo las propias clases de test (`ImportOption.DoNotIncludeTests`).

## 3. Configuración

Dependencias en `src/pom.xml` (ámbito `test`): `junit-jupiter` 5.11.4 y `archunit-junit5` 1.3.0. Las pruebas se ejecutan con:

```
cd src
mvn -Parchitecture-audit test
```

Detalle de configuración: el proyecto tiene un `module-info.java`, por lo que Maven compilaba los tests en modo módulo y no encontraba ArchUnit (error "package ... is not visible, module not in the module graph"). Se resolvió con `<useModulePath>false</useModulePath>` en los plugins `maven-compiler-plugin` y `maven-surefire-plugin`, y excluyendo `module-info.java` de la compilación, sin modificar el código del proyecto.

## 4. Reglas definidas

Se han definido **11 reglas** sobre **3 aspectos estructurales** distintos.

### Dependencias entre capas (`LayerDependencyArchTest`)

| Regla | Resultado |
|---|---|
| `modelNoDependeDeRepository`: model no depende de repository | Pasa |
| `modelNoDependeDeService`: model no depende de service | Pasa |
| `repositoryNoDependeDeService`: repository no depende de service | Pasa |
| `serviceSoloUsaInterfacesDeRepository`: service solo depende de las interfaces de repository | **Falla (30)** |
| `apiNoAccedeDirectamenteARepository`: api no depende de repository | **Falla (15)** |

### Nombres y ubicación (`NamingConventionArchTest`)

| Regla | Resultado |
|---|---|
| `interfacesDeRepositoryEmpiezanPorI`: las interfaces de repository empiezan por `I` | Pasa |
| `clasesServiceEstanEnPaqueteService`: las clases `*Service` están en el paquete service | Pasa |
| `implementacionesRepositoryEstanEnPaqueteRepository`: las implementaciones `*Repository` están en el paquete repository | Pasa |

### Reglas generales de código (`CodingRulesArchTest`)

| Regla | Resultado |
|---|---|
| `ningunaClaseFueraDeApiUsaStandardStreams`: ninguna clase fuera de api accede a la salida estándar | Pasa |
| `ningunaClaseLanzaExcepcionesGenericas`: ninguna clase lanza excepciones genéricas | **Falla (11)** |
| `noHayCiclosEntrePaquetes`: no hay ciclos de dependencias entre paquetes | Pasa |

La regla de salida estándar excluye el paquete `api`, que es la interfaz de consola y donde imprimir es legítimo (mismo criterio que en la issue #7 de Checkstyle). Esta regla analiza accesos directos a `System.out`/`System.err`; no detecta las llamadas a `SQLException.printStackTrace()` mencionadas en la issue #11.

## 5. Resultados

**11 pruebas ejecutadas: 8 pasan y 3 fallan, con un total de 56 violaciones.** Los fallos no son errores de las pruebas, sino discrepancias reales del código respecto a la arquitectura esperada. Las reglas no se han modificado para hacerlas pasar.

| Regla que falla | Violaciones | Issue |
|---|---|---|
| Excepciones genéricas | 11 | #12 |
| Servicios que usan implementaciones concretas | 30 | #13 |
| API que accede a repositorios | 15 | #14 |

Cada issue cita el commit en el que se incorporó la prueba que detecta la discrepancia.

## 6. Análisis de los resultados

- **Arquitectura básica correcta.** Las dependencias entre `model`, `repository` y `service` van en la dirección esperada, no hay ciclos entre paquetes y la nomenclatura es coherente. El diseño en capas se respeta en lo esencial.
- **Interfaces `I*Repository` sin uso (#13).** Existen las cuatro interfaces, pero ningún servicio las usa: `EventService`, `ReservationService` y `UserService` dependen de las clases concretas. Esto acopla la lógica de negocio a JDBC y dificulta sustituir los repositorios por mocks en las pruebas de unidad.
- **Capa de servicios incompleta (#14).** `TicketReservationAPI` usa `TicketCategoryRepository` directamente (líneas 119, 155 y 340) porque no existe un `TicketCategoryService`. Las cuatro creaciones de repositorios del constructor (líneas 35-38) se pueden entender como cableado inicial de la aplicación; el acceso directo en los métodos no tiene esa justificación.
- **Gestión de errores deficiente (#11 y #12).** Los repositorios todavía imprimen algunas `SQLException` con `printStackTrace()` y lanzan `RuntimeException` genéricas. La regla de excepciones genéricas detecta 11 casos; las llamadas a `printStackTrace()` deben localizarse mediante inspección del código hasta que exista una regla que las compruebe directamente.
- **Complemento con Checkstyle.** La regla de Checkstyle de la issue #7 busca `System.out/err.print`; la regla ArchUnit de flujos estándar excluye `api`. Ninguna de las dos detecta `printStackTrace()` en la ejecución actual.

## 7. Conclusiones

ArchUnit ha confirmado que la estructura general de capas es correcta y ha descubierto 3 reglas incumplidas, con 56 violaciones. La más relevante es que los servicios no usan las interfaces de repositorio (#13), porque condiciona cómo se escriben las pruebas de unidad con mocks. La regla de flujos estándar pasa, pero no cubre `printStackTrace()`; la issue #11 debe conservar esa limitación explícita.
