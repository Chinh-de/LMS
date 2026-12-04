package com.lms.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Luật giữa các tầng bên trong module (docs/DAC-TA.md mục 6.3). */
@AnalyzeClasses(packages = "com.lms", importOptions = ImportOption.DoNotIncludeTests.class)
class CleanArchitectureTest {

    // allowEmptyShould: một số tầng chưa có class ở giai đoạn dựng khung

    @ArchTest
    static final ArchRule coreIsFrameworkFree = noClasses()
            .that().resideInAnyPackage("..domain..", "..application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta..", "org.hibernate..",
                    "tools.jackson..", "com.fasterxml..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule domainDependsOnNothingOuter = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.lms..application..", "com.lms..infrastructure..",
                    "com.lms..presentation..", "com.lms..contracts..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule applicationDoesNotDependOnAdapters = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.lms..infrastructure..", "com.lms..presentation..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule presentationDoesNotDependOnInfrastructure = noClasses()
            .that().resideInAPackage("..presentation..")
            .should().dependOnClassesThat().resideInAPackage("com.lms..infrastructure..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule contractsAreIsolated = noClasses()
            .that().resideInAPackage("..contracts..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.lms..domain..", "com.lms..application..",
                    "com.lms..infrastructure..", "com.lms..presentation..",
                    "jakarta.persistence..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule interactorsImplementAnInputBoundary = classes()
            .that().haveSimpleNameEndingWith("Interactor")
            .should().implement(resideInAPackage("com.lms..application.port.in..")
                    .and(simpleNameEndingWith("InputBoundary")));

    /** Áp cho phần đã chuyển sang khuôn mới (ADR-0014); presentation/rest là phần chưa chuyển. */
    @ArchTest
    static final ArchRule controllersSeeOnlyInputBoundaries = noClasses()
            .that().resideInAPackage("..presentation.controller..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.lms..domain..", "com.lms..application.port.out..");
}
