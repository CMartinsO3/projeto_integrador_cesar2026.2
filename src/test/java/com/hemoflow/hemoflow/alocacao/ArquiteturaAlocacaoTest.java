package com.hemoflow.hemoflow.alocacao;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.junit.ArchTag;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Regras de camadas e de fronteira do contexto Alocação (ADR-002 e ADR-003),
 * verificadas a cada build. Se alguém fizer o domínio depender do Spring ou o
 * controller acessar o banco, o pipeline quebra.
 */
@ArchTag("arquitetura")
@AnalyzeClasses(packages = "com.hemoflow.hemoflow", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquiteturaAlocacaoTest {

    private static final String BASE = "com.hemoflow.hemoflow.alocacao";

    @ArchTest
    static final ArchRule camadasSoDependemParaBaixo = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("Apresentação").definedBy(BASE + ".apresentacao..")
            .layer("Aplicação").definedBy(BASE + ".aplicacao..")
            .layer("Domínio").definedBy(BASE + ".dominio..")
            .layer("Dados").definedBy(BASE + ".infraestrutura..")
            .whereLayer("Apresentação").mayNotBeAccessedByAnyLayer()
            .whereLayer("Aplicação").mayOnlyBeAccessedByLayers("Apresentação", "Dados")
            .whereLayer("Domínio").mayOnlyBeAccessedByLayers("Aplicação", "Apresentação", "Dados")
            .whereLayer("Dados").mayNotBeAccessedByAnyLayer();

    @ArchTest
    static final ArchRule dominioEhJavaPuro = classes()
            .that().resideInAPackage(BASE + ".dominio..")
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage("java..", BASE + ".dominio..", "com.hemoflow.hemoflow.dominio")
            .because("o domínio não conhece Spring, JPA, HTTP nem o código legado; "
                    + "TipoSanguineo e Hemocomponente formam o shared kernel");

    @ArchTest
    static final ArchRule dominioSemFrameworks = noClasses()
            .that().resideInAPackage(BASE + ".dominio..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("org.springframework..", "jakarta..", "com.hemoflow.hemoflow.persistencia..",
                    "com.hemoflow.hemoflow.estoque..", "com.hemoflow.hemoflow.api..");

    @ArchTest
    static final ArchRule dominioSoUsaOSharedKernelDoLegado = noClasses()
            .that().resideInAPackage(BASE + ".dominio..")
            .should().dependOnClassesThat(com.tngtech.archunit.base.DescribedPredicate.describe(
                    "classes do pacote legado dominio fora do shared kernel",
                    clazz -> clazz.getPackageName().equals("com.hemoflow.hemoflow.dominio")
                            && !clazz.getSimpleName().equals("TipoSanguineo")
                            && !clazz.getSimpleName().equals("Hemocomponente")));

    @ArchTest
    static final ArchRule aplicacaoNaoConheceJpaNemWeb = noClasses()
            .that().resideInAPackage(BASE + ".aplicacao..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("jakarta.persistence..", "org.springframework.data..", "org.springframework.web..",
                    "com.hemoflow.hemoflow.persistencia..");

    @ArchTest
    static final ArchRule apresentacaoNaoAcessaRepositorios = noClasses()
            .that().resideInAPackage(BASE + ".apresentacao..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("com.hemoflow.hemoflow.persistencia..", "org.springframework.data..",
                    "jakarta.persistence..");

    @ArchTest
    static final ArchRule soAInfraestruturaTocaNoLegado = noClasses()
            .that().resideInAnyPackage(BASE + ".dominio..", BASE + ".aplicacao..", BASE + ".apresentacao..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("com.hemoflow.hemoflow.persistencia..", "com.hemoflow.hemoflow.estoque..")
            .because("o acesso aos contextos legados passa pelas ACLs em alocacao.infraestrutura");
}
