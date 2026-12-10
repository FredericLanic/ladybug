package com.kycox.game;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Le socle des interfaces PC reste sans Swing ni AWT (I17a) : il sert aussi à
 * l'interface libGDX. Swing et AWT venant avec le JDK, le compilateur ne les
 * refuse pas : seule cette règle le fait. Sur le classpath de ce module, elle
 * couvre le cœur, l'assemblage Spring et le socle.
 */
@AnalyzeClasses(packages = "com.kycox.game", importOptions = { ImportOption.DoNotIncludeTests.class,
        DoNotIncludeTestJars.class })
class SocleSansSwingTest {

	@ArchTest
	static final ArchRule socleSansSwingNiAwt = noClasses().should().dependOnClassesThat()
	        .resideInAnyPackage("javax.swing..", "java.awt..");
}
