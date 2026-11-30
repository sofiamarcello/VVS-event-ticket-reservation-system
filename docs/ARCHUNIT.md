# Pruebas de integración estructurales con ArchUnit

**Técnica:** pruebas de integración, dinámicas, estructurales, de caja blanca.
**Herramienta:** [ArchUnit](https://www.archunit.org/) 1.3.0 sobre JUnit 5 (5.10.2), ejecutado con Maven (Surefire 3.2.5) y Java 21.
**Fecha de ejecución:** 29 de noviembre de 2026.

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

Dependencias en `src/pom.xml` (ámbito `test`): `junit-jupiter` 5.10.2 y `archunit-junit5` 1.3.0. Las pruebas se ejecutan con:

```
cd src
mvn clean test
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
| `serviceSoloUsaInterfacesDeRepository`: service solo depende de las interfaces de repository | **Falla (27)** |
| `apiNoAccedeDirectamenteARepository`: api no depende de repository | **Falla (11)** |

### Nombres y ubicación (`NamingConventionArchTest`)

| Regla | Resultado |
|---|---|
| `interfacesDeRepositoryEmpiezanPorI`: las interfaces de repository empiezan por `I` | Pasa |
| `clasesServiceEstanEnPaqueteService`: las clases `*Service` están en el paquete service | Pasa |
| `implementacionesRepositoryEstanEnPaqueteRepository`: las implementaciones `*Repository` están en el paquete repository | Pasa |

### Reglas generales de código (`CodingRulesArchTest`)

| Regla | Resultado |
|---|---|
| `ningunaClaseFueraDeApiUsaStandardStreams`: ninguna clase fuera de api accede a la salida estándar | **Falla (15)** |
| `ningunaClaseLanzaExcepcionesGenericas`: ninguna clase lanza excepciones genéricas | **Falla (11)** |
| `noHayCiclosEntrePaquetes`: no hay ciclos de dependencias entre paquetes | Pasa |

La regla de salida estándar excluye el paquete `api`, que es la interfaz de consola y donde imprimir es legítimo (mismo criterio que en la issue #7 de Checkstyle).

## 5. Resultados

**11 pruebas ejecutadas: 7 pasan y 4 fallan, con un total de 64 violaciones.** Los fallos no son errores de las pruebas, sino discrepancias reales del código respecto a la arquitectura esperada. Las reglas no se han modificado para hacerlas pasar.

| Regla que falla | Violaciones | Issue |
|---|---|---|
| Salida estándar fuera de `api` | 15 | #11 |
| Excepciones genéricas | 11 | #12 |
| Servicios que usan implementaciones concretas | 27 | #13 |
| API que accede a repositorios | 11 | #14 |

Cada issue cita el commit en el que se incorporó la prueba que detecta la discrepancia: `[HASH]`.

## 6. Análisis de los resultados

- **Arquitectura básica correcta.** Las dependencias entre `model`, `repository` y `service` van en la dirección esperada, no hay ciclos entre paquetes y la nomenclatura es coherente. El diseño en capas se respeta en lo esencial.
- **Interfaces `I*Repository` sin uso (#13).** Existen las cuatro interfaces, pero ningún servicio las usa: `EventService`, `ReservationService` y `UserService` dependen de las clases concretas. Esto acopla la lógica de negocio a JDBC y dificulta sustituir los repositorios por mocks en las pruebas de unidad.
- **Capa de servicios incompleta (#14).** `TicketReservationAPI` usa `TicketCategoryRepository` directamente (líneas 119, 155 y 340) porque no existe un `TicketCategoryService`. Las cuatro creaciones de repositorios del constructor (líneas 35-38) se pueden entender como cableado inicial de la aplicación; el acceso directo en los métodos no tiene esa justificación.
- **Gestión de errores deficiente (#11 y #12).** Los repositorios imprimen las `SQLException` con `printStackTrace()` y lanzan `RuntimeException` genéricas. El llamador no puede distinguir ni tratar los errores. Estos defectos afectan al diseño de las pruebas, porque no es posible verificar un error concreto.
- **Complemento con Checkstyle.** El uso de `printStackTrace()` no lo detecta la regla de Checkstyle (issue #7), que solo busca `System.out/err.print`. ArchUnit lo encuentra al analizar el acceso a los flujos estándar, por lo que ambas herramientas se complementan.

## 7. Conclusiones

ArchUnit ha confirmado que la estructura general de capas es correcta y ha descubierto 4 discrepancias concretas, todas con repercusión en la testabilidad del sistema. La más relevante es que los servicios no usan las interfaces de repositorio (#13), porque condiciona cómo se escriben las pruebas de unidad con mocks. Las correcciones no se han aplicado: quedan registradas como issues para decidir en equipo.
