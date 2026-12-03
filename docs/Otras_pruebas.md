# Técnicas sin hallazgos: pruebas unitarias, análisis estático, pruebas no funcionales y cobertura

Este documento recoge las partes del trabajo en las que **no se detectaron errores ni defectos** en el proyecto, y explica brevemente qué hace cada herramienta o técnica. Los errores encontrados en el resto del trabajo (pruebas de integración y mutación) están documentados en sus issues de GitHub y en `PIT.md`.

---

## 1. xUnit

**Qué es.** xUnit es la familia de herramientas de pruebas unitarias (en Java, JUnit). Cada prueba ejecuta una unidad del código (una clase o un método) con unos datos de entrada y comprueba con una aserción que el resultado coincide con el esperado. 

**Cómo se aplicó.**

- Un fichero de prueba por unidad, con nombre y ubicación adecuados.
- Varios casos de prueba por cada funcionalidad pública.
- Datos de entrada elegidos de forma estructurada: particiones equivalentes, valores frontera y datos aleatorios.

**Resultado.** Las pruebas unitarias se ejecutaron sin detectar fallos: el comportamiento observado coincide con el esperado en todas las unidades probadas. **No se abrió ninguna issue** derivada de esta técnica.

---

## 2. SpotBugs

**Qué es.** SpotBugs es una herramienta de análisis estático: examina el código ya compilado (bytecode) **sin ejecutarlo** y busca patrones conocidos de error, como referencias nulas sin comprobar, recursos sin cerrar, comparaciones incorrectas o malas prácticas de concurrencia. Es de "caja blanca" porque analiza el código interno.

**Cómo se aplicó.** Se integró la herramienta en el proyecto y se analizó el código fuente.

**Resultado.** El análisis **no informó de defectos relevantes**. Por tanto no se derivaron pruebas nuevas ni issues de esta técnica.

---

## 3. JETM

**Qué es.** JETM (Java Execution Time Measurement Library) es una librería para **medir tiempos de ejecución** de fragmentos de código. Sirve para comprobar requisitos no funcionales, en particular el rendimiento: cuánto tarda en responder una operación y si respeta un límite razonable.

**Cómo se aplicó.** Se definieron pruebas no funcionales de los requisitos de rendimiento.

**Resultado.** Los tiempos medidos **cumplen los límites definidos**. No se detectaron problemas de rendimiento ni se abrieron issues.

---

## 4. Análisis de cobertura

**Qué es.** La cobertura mide qué parte del código se ejecuta al lanzar las pruebas (líneas, ramas, métodos). Una herramienta de cobertura (p. ej. JaCoCo) genera un informe que muestra qué líneas fueron ejecutadas y cuáles no. Una cobertura alta no garantiza que las pruebas sean buenas, pero una cobertura baja señala código que nadie comprueba.

No se detectaron errores durante este análisis, y no se abrió ninguna issue.
