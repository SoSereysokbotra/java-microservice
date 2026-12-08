package dev.khmercraft.test.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.domain.PackageMatcher;
import java.util.Collection;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;

/** Inherit this test in each service and return its root package to enforce the shared layer rules. */
public abstract class ArchUnitBaseTest {

    protected abstract String servicePackage();

    /** Production-only by default; a base-rule test may override this for isolated test fixtures. */
    protected boolean includeTestClasses() {
        return false;
    }

    @Test
    void apiMustNotDependOnRepositories() {
        noClasses()
                .that()
                .resideInAPackage("..api..")
                .should()
                .dependOnClassesThat()
                .resideInAPackage("..repo..")
                .check(importedServiceClasses());
    }

    @Test
    void domainMustNotDependOnOtherLayersOrFrameworks() {
        noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "..api..",
                        "..service..",
                        "..repo..",
                        "..event..",
                        "org.springframework..",
                        "org.springframework.web..",
                        "org.springframework.http..",
                        "jakarta.servlet..",
                        "com.fasterxml.jackson..")
                .check(importedServiceClasses());
    }

    @Test
    void transactionsMustBeDeclaredOnlyInServiceLayer() {
        Collection<JavaClass> classes = importedServiceClasses();
        for (JavaClass type : classes) {
            if (isOutsideServiceLayer(type.getPackageName())) {
                assertFalse(type.isAnnotatedWith(Transactional.class),
                        () -> type.getName() + " declares @Transactional outside service/");
                type.getMethods().forEach(method -> assertFalse(
                        method.isAnnotatedWith(Transactional.class),
                        () -> method.getFullName() + " declares @Transactional outside service/"));
                type.getConstructors().forEach(constructor -> assertFalse(
                        constructor.isAnnotatedWith(Transactional.class),
                        () -> constructor.getFullName() + " declares @Transactional outside service/"));
            }
        }
    }

    private boolean isOutsideServiceLayer(String packageName) {
        return !PackageMatcher.of("..service..").matches(packageName);
    }

    private JavaClasses importedServiceClasses() {
        ClassFileImporter importer = new ClassFileImporter();
        if (!includeTestClasses()) {
            importer = importer.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS);
        }
        return importer.importPackages(servicePackage());
    }
}
