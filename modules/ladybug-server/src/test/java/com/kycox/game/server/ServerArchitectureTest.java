package com.kycox.game.server;

import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.name;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Le serveur tourne sans écran. Le desktop n'est pas une dépendance du module (le
 * compilateur le refuse déjà), mais AWT, Swing et le son font partie du JDK.
 */
@AnalyzeClasses(packages = "com.kycox.game", importOptions = ImportOption.DoNotIncludeTests.class)
class ServerArchitectureTest {

	@ArchTest
	static final ArchRule serverHasNoScreenNorSound = noClasses().should().dependOnClassesThat()
	        .resideInAnyPackage("java.awt..", "javax.swing..", "javax.sound..", "com.kycox.game.launcher..",
	                "com.kycox.game.engine.view..", "com.kycox.game.engine.loop..")
	        .because("le serveur n'a ni écran, ni carte son");

	@ArchTest
	static final ArchRule noPlayerCanStopTheServer = noClasses().should()
	        .callMethodWhere(target(name("programForceExit")))
	        .because("programForceExit arrête la machine virtuelle : un navigateur ne doit jamais l'obtenir");
}
