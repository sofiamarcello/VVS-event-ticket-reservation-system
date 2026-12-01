package com.ticketsystem.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static com.tngtech.archunit.library.GeneralCodingRules.ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Aspecto estructural 3: reglas generales de codigo y ausencia de ciclos.
 */
@AnalyzeClasses(packages = "com.ticketsystem",
        importOptions = ImportOption.DoNotIncludeTests.class)
class CodingRulesArchTest {

    /**
     * Se excluye el paquete api: es la interfaz de consola y imprimir por pantalla
     * es su funcion (mismo criterio que en la issue #7 de Checkstyle).
     */
    @ArchTest
    static final ArchRule ningunaClaseFueraDeApiUsaStandardStreams =
            noClasses().that().resideOutsideOfPackage("..api..")
                    .should(ACCESS_STANDARD_STREAMS);

    @ArchTest
    static final ArchRule ningunaClaseLanzaExcepcionesGenericas =
            NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS;

    @ArchTest
    static final ArchRule noHayCiclosEntrePaquetes =
            slices().matching("com.ticketsystem.(*)..").should().beFreeOfCycles();
}