package com.kycox.game.protocol;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Le protocole reste indépendant de toute application. Swing et AWT font partie du
 * JDK : le pom ne les empêche pas, d'où cette règle. Le desktop, lui, n'est pas une
 * dépendance du module : le compilateur le refuse déjà.
 */
@AnalyzeClasses(packages = "com.kycox.game.protocol", importOptions = ImportOption.DoNotIncludeTests.class)
class ProtocolArchitectureTest {

	@ArchTest
	static final ArchRule protocolDoesNotKnowAnyApplication = noClasses().should().dependOnClassesThat()
	        .resideInAnyPackage("java.awt..", "javax.swing..", "javax.sound..", "org.springframework..")
	        .because("le serveur et d'autres clients utilisent le protocole sans écran ni Spring");
}
