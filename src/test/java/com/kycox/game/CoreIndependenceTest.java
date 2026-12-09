package com.kycox.game;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.freeze.FreezingArchRule;

/**
 * Étape 8.5a : le futur module {@code ladybug-core} ne doit connaître ni Spring, ni AWT, ni
 * Swing, ni {@code javax.sound}, pour tourner un jour sur Android et sur un serveur.
 *
 * <p>Le cœur est déjà en grande partie propre, mais pas encore tout à fait : les écarts
 * d'aujourd'hui sont <strong>gelés</strong> dans {@code src/test/resources/archunit_store}.
 * C'est l'inventaire du travail de 8.5b (sortir AWT et le son) et de 8.5c (sortir Spring).
 * Un nouvel écart fait échouer le build ; chaque écart corrigé disparaît de la liste.
 *
 * <p>Les packages {@code constant} et {@code tools} en font partie : le cœur s'en sert, et
 * leurs classes d'images et de dessin devront partir côté vue.
 */
@AnalyzeClasses(packages = "com.kycox.game", importOptions = ImportOption.DoNotIncludeTests.class)
class CoreIndependenceTest {

	/**
	 * Les packages du futur cœur (voir {@code ArchitectureTest}, plus constant, tools, les réglages
	 * et engine.sound depuis l'étape 8.5b-3b).
	 */
	private static final String[] FUTURE_CORE = { "com.kycox.game.engine.model..", "com.kycox.game.engine.score..",
	        "com.kycox.game.engine.message..", "com.kycox.game.engine.sound..", "com.kycox.game.maze..",
	        "com.kycox.game.body..", "com.kycox.game.input..", "com.kycox.game.snapshot..",
	        "com.kycox.game.preferences..", "com.kycox.game.properties..", "com.kycox.game.constant..",
	        "com.kycox.game.tools.." };

	@ArchTest
	static final ArchRule coreIsFreeOfSpringScreenAndSound = FreezingArchRule.freeze(noClasses().that()
	        .resideInAnyPackage(FUTURE_CORE).should().dependOnClassesThat()
	        .resideInAnyPackage("org.springframework..", "java.awt..", "javax.swing..", "javax.sound..")
	        .because("le futur ladybug-core doit tourner sans Spring, sans écran et sans carte son (Android, serveur)"));
}
