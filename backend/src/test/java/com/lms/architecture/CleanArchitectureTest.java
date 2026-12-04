package com.lms.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.nameMatching;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Luật phụ thuộc giữa các tầng (ADR-0015). Phụ thuộc hướng vào trong:
 * presentation, infrastructure -> application -> domain -> kernel. config là composition root.
 */
@AnalyzeClasses(packages = "com.lms", importOptions = ImportOption.DoNotIncludeTests.class)
class CleanArchitectureTest {

    private static final String[] FRAMEWORKS = {
            "org.springframework..", "jakarta..", "org.hibernate..", "tools.jackson..", "com.fasterxml.."};

    @ArchTest
    static final ArchRule coreIsFrameworkFree = noClasses()
            .that().resideInAnyPackage("com.lms.kernel..", "com.lms.domain..", "com.lms.application..")
            .should().dependOnClassesThat().resideInAnyPackage(FRAMEWORKS);

    @ArchTest
    static final ArchRule kernelDependsOnNothing = noClasses()
            .that().resideInAPackage("com.lms.kernel..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.lms.domain..", "com.lms.application..", "com.lms.infrastructure..",
                    "com.lms.presentation..", "com.lms.config..");

    @ArchTest
    static final ArchRule domainDependsOnNothingOuter = noClasses()
            .that().resideInAPackage("com.lms.domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.lms.application..", "com.lms.infrastructure..",
                    "com.lms.presentation..", "com.lms.config..");

    @ArchTest
    static final ArchRule applicationDoesNotDependOnAdapters = noClasses()
            .that().resideInAPackage("com.lms.application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.lms.infrastructure..", "com.lms.presentation..", "com.lms.config..");

    /** Event và API dùng chung là kiểu thuần, không lộ domain hay chi tiết lưu trữ. */
    @ArchTest
    static final ArchRule sharedApiIsPlain = noClasses()
            .that().resideInAnyPackage("com.lms.application.api..", "com.lms.application.event..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.lms.domain..", "com.lms.application.usecase..", "com.lms.application.query..",
                    "com.lms.application.port..", "jakarta.persistence..");

    @ArchTest
    static final ArchRule infrastructureDoesNotDependOnPresentation = noClasses()
            .that().resideInAPackage("com.lms.infrastructure..")
            .should().dependOnClassesThat().resideInAnyPackage("com.lms.presentation..", "com.lms.config..");

    @ArchTest
    static final ArchRule presentationDoesNotDependOnInfrastructure = noClasses()
            .that().resideInAPackage("com.lms.presentation..")
            .should().dependOnClassesThat().resideInAnyPackage("com.lms.infrastructure..", "com.lms.config..");

    /** ADR-0014: presentation chỉ đi qua input interface. */
    @ArchTest
    static final ArchRule presentationUsesInputInterfaces = noClasses()
            .that().resideInAPackage("com.lms.presentation..")
            .should().dependOnClassesThat().resideInAnyPackage("com.lms.domain..", "com.lms.application.port..")
            .orShould().dependOnClassesThat(resideInAPackage("com.lms.application..")
                    .and(nameMatching(".*(UseCase|UseCases|Query|Queries)")));
}
