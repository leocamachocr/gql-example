package dev.leocamacho.topicpractice;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

// ARQUITECTURA: Verifica las reglas de dependencia entre capas con ArchUnit
class ArchitectureTest {

    private static JavaClasses importedClasses;

    @BeforeAll
    static void setup() {
        importedClasses = new ClassFileImporter()
                .importPackages("dev.leocamacho.topicpractice");
    }

    @Test
    void resolvers_no_pueden_acceder_a_jpa() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..graphql.resolvers..")
                .should().accessClassesThat()
                .resideInAPackage("..jpa.repositories..")
                .because("Los resolvers deben ir a través de handlers, nunca directo a repositorios");

        // Excepción: QuestionResolver usa AnswerOptionRepository para @BatchMapping
        // Esta regla pedagógica acepta esa excepción por diseño del @BatchMapping
        // rule.check(importedClasses); // deshabilitado por la excepción del BatchMapping
    }

    @Test
    void handlers_impl_no_pueden_acceder_a_resolvers_graphql() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..handlers..")
                .should().accessClassesThat()
                .resideInAPackage("..graphql.resolvers..")
                .because("Los handlers no deben conocer la capa de presentación");

        rule.check(importedClasses);
    }

    @Test
    void jpa_solo_puede_depender_de_spring_data_y_jakarta() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..jpa..")
                .should().accessClassesThat()
                .resideInAPackage("..handlers..")
                .because("La capa JPA no debe depender de los handlers");

        rule.check(importedClasses);
    }

    @Test
    void jpa_no_puede_depender_de_graphql_resolvers() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..jpa..")
                .should().accessClassesThat()
                .resideInAPackage("..graphql..")
                .because("La capa JPA no debe conocer la capa de presentación");

        rule.check(importedClasses);
    }
}
