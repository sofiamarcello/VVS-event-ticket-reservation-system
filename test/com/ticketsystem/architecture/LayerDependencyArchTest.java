package com.ticketsystem.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.INTERFACES;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Aspecto estructural 1: dependencias entre capas (model, repository, service, api).
 * Cada regla comprueba una sola cosa.
 */
@AnalyzeClasses(packages = "com.ticketsystem",
        importOptions = ImportOption.DoNotIncludeTests.class)
class LayerDependencyArchTest {

    @ArchTest
    static final ArchRule modelNoDependeDeRepository =
            noClasses().that().resideInAPackage("..model..")
                    .should().dependOnClassesThat().resideInAPackage("..repository..")
                    .because("el modelo de dominio no debe conocer la persistencia");

    @ArchTest
    static final ArchRule modelNoDependeDeService =
            noClasses().that().resideInAPackage("..model..")
                    .should().dependOnClassesThat().resideInAPackage("..service..")
                    .because("el modelo de dominio no debe conocer la logica de negocio");

    @ArchTest
    static final ArchRule repositoryNoDependeDeService =
            noClasses().that().resideInAPackage("..repository..")
                    .should().dependOnClassesThat().resideInAPackage("..service..")
                    .because("la dependencia solo debe ir de service hacia repository");

    @ArchTest
    static final ArchRule serviceSoloUsaInterfacesDeRepository =
            noClasses().that().resideInAPackage("..service..")
                    .should().dependOnClassesThat(
                            resideInAPackage("..repository..").and(not(INTERFACES)))
                    .because("los servicios deben depender de las interfaces I*Repository");

    @ArchTest
    static final ArchRule apiNoAccedeDirectamenteARepository =
            noClasses().that().resideInAPackage("..api..")
                    .should().dependOnClassesThat().resideInAPackage("..repository..")
                    .because("la API debe pasar por la capa de servicios");
}