package com.lms.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.nameMatching;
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

    /** ADR-0014: presentation chỉ đi qua input interface. */
    @ArchTest
    static final ArchRule presentationUsesInputInterfaces = noClasses()
            .that().resideInAPackage("com.lms..presentation..")
            .should().dependOnClassesThat().resideInAnyPackage("com.lms..domain..", "com.lms..application.port..")
            .orShould().dependOnClassesThat(resideInAPackage("com.lms..application..")
                    .and(nameMatching(".*(UseCase|UseCases|Query|Queries)")))
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule contractsAreIsolated = noClasses()
            .that().resideInAPackage("..contracts..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.lms..domain..", "com.lms..application..",
                    "com.lms..infrastructure..", "com.lms..presentation..",
                    "jakarta.persistence..")
            .allowEmptyShould(true);
}
