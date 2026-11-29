[CHECKSTYLE.md](https://github.com/user-attachments/files/35573817/CHECKSTYLE.md)
# Análisis estático no funcional con Checkstyle

**Técnica:** pruebas de unidad, estáticas, no funcionales, de caja blanca.
**Herramienta:** [Checkstyle](https://checkstyle.sourceforge.io/) 9.3 con Maven (`maven-checkstyle-plugin` 3.3.1).
**Fecha de ejecución:** 29 de noviembre de 2026.

## 1. Objetivo

Comprobar de forma automática la calidad no funcional del código fuente del sistema de reservas de entradas (nomenclatura, encapsulamiento, complejidad, documentación y buenas prácticas), sin ejecutar el programa. Los hallazgos se registran como *issues* en el repositorio.

## 2. Configuración

| Elemento | Ubicación | Contenido |
|---|---|---|
| `pom.xml` | `src/pom.xml` | Solo el plugin de Checkstyle. Los fuentes son el propio directorio `src` |
| `checkstyle.xml` | `src/checkstyle.xml` | Reglas propias (ver más abajo) |

Decisiones de configuración:

- No se usó `google_checks.xml` porque genera cientos de avisos de indentación sin interés para este análisis. Se definió un conjunto propio de reglas.
- `failOnViolation=false`: el informe se genera sin interrumpir la compilación, ya que el objetivo es analizar los resultados.
- Se excluye `module-info.java`, porque el analizador de Checkstyle 9.3 no puede procesar su sintaxis y hace fallar la ejecución. No es un defecto del código del proyecto.

Reglas activas:

| Categoría | Reglas |
|---|---|
| Nomenclatura | `TypeName`, `MethodName`, `ConstantName`, `MemberName`, `ParameterName`, `LocalVariableName`, `PackageName` |
| Encapsulamiento y diseño | `VisibilityModifier`, `FinalClass`, `HideUtilityClassConstructor` |
| Complejidad y tamaño | `CyclomaticComplexity` (máx. 8), `MethodLength` (máx. 40), `ParameterNumber` (máx. 5) |
| Salud del código | `EmptyCatchBlock`, `EmptyBlock`, `MagicNumber`, `MissingSwitchDefault`, `EqualsHashCode`, `UnusedImports`, `AvoidStarImport`, `NeedBraces`, `NewlineAtEndOfFile` |
| Documentación | `MissingJavadocMethod` (ámbito público), `MissingJavadocType` |
| Personalizada | `RegexpSingleline`: prohíbe `System.out/err.print` |

## 3. Cómo reproducir

```
cd src
mvn checkstyle:checkstyle
```

El informe se genera en `src/target/site/checkstyle.html` y el XML en `src/target/checkstyle-result.xml`. Una copia del XML de esta ejecución está en [`reports/checkstyle-result.xml`](reports/checkstyle-result.xml).

## 4. Resultados

Se analizaron **20 archivos** y se obtuvieron **257 avisos** (todos de severidad *warning*; ningún error).

| Regla | Avisos | Issue |
|---|---|---|
| `MissingJavadocMethod` | 95 | #6 |
| `RegexpSingleline` (System.out/err) | 90 | #7 |
| `MagicNumber` | 31 | #5 |
| `MissingJavadocType` | 12 | #6 |
| `NewlineAtEndOfFile` | 9 | #8 |
| `MethodLength` | 6 | #3 |
| `AvoidStarImport` | 5 | #9 |
| `CyclomaticComplexity` | 2 | #3 |
| `ParameterNumber` | 2 | #4 |
| `EmptyBlock` | 2 | #1 |
| `HideUtilityClassConstructor` | 2 | #10 |
| `VisibilityModifier` | 1 | #2 |
| **Total** | **257** | |

Archivos con más avisos: `TicketReservationAPI.java` (105), `Event.java` (18), `ReservationRepository.java` (17), `User.java` (16), `Reservation.java` (15) y `TicketCategory.java` (14).

## 5. Issues derivadas de los hallazgos

Cada issue tiene un único objetivo, explica la discrepancia y cita la herramienta, la regla, el archivo y la línea.

| Issue | Tema | Prioridad |
|---|---|---|
| #1 | Bloques vacíos en `EventRepository` (líneas 81 y 147), que pueden ocultar errores | Alta |
| #2 | Campo `scanner` no privado en `TicketReservationAPI` (línea 31) | Media |
| #3 | Métodos demasiado largos o con complejidad ciclomática alta (`run`: complejidad 20, 68 líneas) | Media |
| #4 | Constructores con más de 5 parámetros (`Event`: 6, `Reservation`: 7) | Media |
| #5 | Números mágicos | Baja/media |
| #6 | Falta de Javadoc en clases y métodos públicos | Baja |
| #7 | Uso de `System.out/err` en `TicketReservationAPI` | Baja (falso positivo parcial) |
| #8 | 9 archivos sin salto de línea final | Baja |
| #9 | 5 imports con `.*` | Baja |
| #10 | Clases de utilidad con constructor público | Baja |

## 6. Análisis de los resultados

No todos los avisos tienen el mismo valor. Se separaron los defectos reales de los falsos positivos:

- **Defectos reales más relevantes:** los bloques vacíos (#1), que pueden silenciar errores, y los métodos de `TicketReservationAPI` con complejidad muy alta (#3). `run` tiene complejidad ciclomática 20, lo que implica muchos caminos que probar.
- **Falsos positivos parciales:**
  - *`System.out/err` (#7):* los 90 avisos están en `TicketReservationAPI`, que es la interfaz de consola. Imprimir por pantalla es su función. Ninguna otra clase (model, repository, service, util) imprime por consola, lo cual es correcto.
  - *Números mágicos (#5):* 27 de los 31 son índices posicionales de parámetros JDBC (por ejemplo `setString(3, ...)`), que no tienen significado propio. Solo los de `TicketReservationAPI` (opciones de menú) y `Reservation` (línea 40) justifican una constante con nombre.
- **Defectos de convención:** el resto (Javadoc, imports, salto de línea, constructores de utilidades) no afecta al comportamiento, pero afecta a la mantenibilidad. El Javadoc ausente también dificulta diseñar pruebas de caja negra, porque no queda escrito el contrato de cada método.

## 7. Correcciones aplicadas

Ninguna. El código no se ha modificado: el objetivo de esta fase es analizar y documentar, y las correcciones podrían interferir con las pruebas que desarrollan otros miembros del equipo. Las issues quedan abiertas para decidir en equipo cuáles se corrigen.

*(Si se corrige alguna issue, anotar aquí el commit y el número, por ejemplo: "Issue #8 corregida en el commit abc1234".)*

## 8. Conclusiones

La ejecución de Checkstyle ha puesto de manifiesto 257 avisos concentrados en 12 reglas, que se agrupan en 10 issues. El problema de fondo más importante es la complejidad de `TicketReservationAPI`, que concentra el 41 % de los avisos y es difícil de probar. Los bloques vacíos de `EventRepository` son el hallazgo con mayor riesgo funcional.
