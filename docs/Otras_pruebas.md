# Técnicas sin hallazgos: pruebas unitarias, análisis estático, pruebas no funcionales y cobertura

Este documento recoge las partes del trabajo en las que **no se detectaron errores ni defectos** en el proyecto, y explica brevemente qué hace cada herramienta o técnica. Los errores encontrados en el resto del trabajo (pruebas de integración y mutación) están documentados en sus issues de GitHub y en `PIT.md`.

---

## 1. Pruebas unitarias dinámicas funcionales de caja negra (familia xUnit)

**Qué es.** xUnit es la familia de herramientas de pruebas unitarias (en Java, JUnit). Cada prueba ejecuta una unidad del código (una clase o un método) con unos datos de entrada y comprueba con una aserción que el resultado coincide con el esperado. Se llama "de caja negra" porque se diseñan a partir de lo que la unidad *debe hacer* (su especificación), sin mirar su código interno.

**Cómo se aplicó.**

- Un fichero de prueba por unidad, con nombre y ubicación adecuados.
- Varios casos de prueba por cada funcionalidad pública.
- Datos de entrada elegidos de forma estructurada: particiones equivalentes, valores frontera y datos aleatorios.
- Un único `assert` por prueba.
- Uso de mocks cuando una unidad depende de otras clases o de la base de datos.

**Resultado.** Las pruebas unitarias se ejecutaron sin detectar fallos: el comportamiento observado coincide con el esperado en todas las unidades probadas. **No se abrió ninguna issue** derivada de esta técnica.

---

## 2. Pruebas unitarias estáticas funcionales de caja blanca (tipo SpotBugs)

**Qué es.** SpotBugs es una herramienta de análisis estático: examina el código ya compilado (bytecode) **sin ejecutarlo** y busca patrones conocidos de error, como referencias nulas sin comprobar, recursos sin cerrar, comparaciones incorrectas o malas prácticas de concurrencia. Es de "caja blanca" porque analiza el código interno.

**Cómo se aplicó.** Se integró la herramienta en el proyecto y se analizó el código fuente [COMPLETAR: versión de SpotBugs y comando o plugin usado, p. ej. `mvn spotbugs:check`].

**Resultado.** El análisis **no informó de defectos relevantes** [COMPLETAR: confirmar, o indicar cuántos avisos aparecieron y por qué no son errores reales]. Por tanto no se derivaron pruebas nuevas ni issues de esta técnica.

---

## 3. Pruebas de sistema dinámicas no funcionales de caja blanca (tipo JETM)

**Qué es.** JETM (Java Execution Time Measurement Library) es una librería para **medir tiempos de ejecución** de fragmentos de código. Sirve para comprobar requisitos no funcionales, en particular el rendimiento: cuánto tarda en responder una operación y si respeta un límite razonable.

**Cómo se aplicó.** Se definieron pruebas no funcionales de los requisitos de rendimiento, tanto a nivel de unidad como a nivel de integración, con nombres representativos y ubicadas en la clase de pruebas adecuada [COMPLETAR: nombre de las clases y de los requisitos medidos, p. ej. tiempo máximo de `findAll` o de guardar un evento].

**Resultado.** Los tiempos medidos **cumplen los límites definidos** [COMPLETAR: añadir 1 o 2 valores medidos si los tienes]. No se detectaron problemas de rendimiento ni se abrieron issues.

---

## 4. Análisis de cobertura

**Qué es.** La cobertura mide qué parte del código se ejecuta al lanzar las pruebas (líneas, ramas, métodos). Una herramienta de cobertura (p. ej. JaCoCo) genera un informe que muestra qué líneas fueron ejecutadas y cuáles no. Una cobertura alta no garantiza que las pruebas sean buenas, pero una cobertura baja señala código que nadie comprueba.

**Cómo se aplicó.** [COMPLETAR: herramienta utilizada y comando] sobre el conjunto de pruebas del proyecto.

**Resultado.** [COMPLETAR: escoger una de las dos opciones]

- *Opción A:* se alcanzó una cobertura del **100 %** de [líneas / ramas].
- *Opción B:* se alcanzó una cobertura del **[X] %**. El código no cubierto es [indicar cuál] y no se cubre porque [justificar, p. ej. bloques `catch` con `printStackTrace()` que solo se ejecutan si falla la base de datos, o clases excluidas del análisis como `api` y `util`].

No se detectaron errores durante este análisis, y no se abrió ninguna issue.

---

## 5. Resumen

| Técnica | Herramienta | Errores detectados | Issues abiertas |
|---|---|---|---|
| Unitarias dinámicas de caja negra | JUnit (xUnit) | Ninguno | 0 |
| Estáticas de caja blanca | SpotBugs | Ninguno | 0 |
| No funcionales de caja blanca | JETM | Ninguno | 0 |
| Análisis de cobertura | [COMPLETAR] | Ninguno | 0 |
