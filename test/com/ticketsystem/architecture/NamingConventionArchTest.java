package com.ticketsystem.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Aspecto estructural 2: convenciones de nombres y ubicacion de las clases.
 */
@AnalyzeClasses(packages = "com.ticketsystem",
        importOptions = ImportOption.DoNotIncludeTests.class)
class NamingConventionArchTest {

    @ArchTest
    static final ArchRule interfacesDeRepositoryEmpiezanPorI =
            classes().that().resideInAPackage("..repository..").and().areInterfaces()
                    .should().haveSimpleNameStartingWith("I");

    @ArchTest
    static final ArchRule clasesServiceEstanEnPaqueteService =
            classes().that().haveSimpleNameEndingWith("Service")
                    .should().resideInAPackage("..service..");

    @ArchTest
    static final ArchRule implementacionesRepositoryEstanEnPaqueteRepository =
            classes().that().haveSimpleNameEndingWith("Repository").and().areNotInterfaces()
                    .should().resideInAPackage("..repository..");
}