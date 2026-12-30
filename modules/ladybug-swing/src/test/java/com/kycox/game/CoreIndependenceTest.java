/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.kycox.game;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTag;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Étape 8.5a : le futur module {@code ladybug-core} ne doit connaître ni Spring, ni AWT, ni
 * Swing, ni {@code javax.sound}, pour tourner un jour sur Android et sur un serveur.
 *
 * <p>Les écarts de départ (262 en 8.5a) étaient gelés dans un registre ; 8.5b (AWT, Swing,
 * son) puis 8.5c (Spring) les ont tous corrigés. Depuis la fin de 8.5c, le registre est supprimé :
 * la règle est ordinaire, et le moindre nouvel écart fait échouer le build.
 *
 * <p>Les packages {@code constant} et {@code tools} en font partie : le cœur s'en sert, et
 * leurs classes d'images et de dessin devront partir côté vue.
 */
@AnalyzeClasses(packages = "com.kycox.game", importOptions = { ImportOption.DoNotIncludeTests.class,
        DoNotIncludeTestJars.class })
@ArchTag("architecture")
class CoreIndependenceTest {

	/**
	 * Les packages du futur cœur (voir {@code ArchitectureTest}, plus constant, tools, les réglages
	 * et engine.sound depuis l'étape 8.5b-3b).
	 */
	private static final String[] FUTURE_CORE = { "com.kycox.game.engine.model..", "com.kycox.game.engine.score..",
	        "com.kycox.game.engine.message..", "com.kycox.game.engine.sound..", "com.kycox.game.maze..",
	        "com.kycox.game.body..", "com.kycox.game.input..", "com.kycox.game.snapshot..",
	        "com.kycox.game.preferences..", "com.kycox.game.properties..", "com.kycox.game.constant..",
	        "com.kycox.game.tools..", "com.kycox.game.visibility.." };

	/** L'assemblage sans Spring (plan 15f, A2) est dans le cœur, mais le cœur l'ignore. */
	private static final String ASSEMBLY = "com.kycox.game.assembly..";

	@ArchTest
	static final ArchRule coreIgnoresItsAssembly = noClasses().that().resideInAnyPackage(FUTURE_CORE).should()
	        .dependOnClassesThat().resideInAnyPackage(ASSEMBLY)
	        .because("l'assemblage est le bord du cœur : aucune classe du jeu ne le connaît");

	@ArchTest
	static final ArchRule assemblyIsFreeOfSpringScreenAndSound = noClasses().that().resideInAnyPackage(ASSEMBLY)
	        .should().dependOnClassesThat()
	        .resideInAnyPackage("org.springframework..", "java.awt..", "javax.swing..", "javax.sound..",
	                "com.badlogic..", "android..")
	        .because("GameAssembly sert justement à assembler une partie sur Android et sous libGDX");

	@ArchTest
	static final ArchRule coreIsFreeOfSpringScreenAndSound = noClasses().that()
	        .resideInAnyPackage(FUTURE_CORE).should().dependOnClassesThat()
	        .resideInAnyPackage("org.springframework..", "java.awt..", "javax.swing..", "javax.sound..",
	                "com.badlogic..", "android..")
	        .because("le futur ladybug-core doit tourner sans Spring, sans écran et sans carte son (Android, serveur)");

	/**
	 * La frontière entre le futur cœur et le reste (8.5d-0) : le cœur n'importe jamais les vues, les
	 * contrôleurs, la boucle Swing, l'assemblage Spring ni le lancement. Les modules Maven de 8.5d-2
	 * l'imposeront au compilateur ; cette règle le vérifie dès maintenant.
	 */
	@ArchTest
	static final ArchRule coreDoesNotReachOutsideTheCore = noClasses().that().resideInAnyPackage(FUTURE_CORE)
	        .should().dependOnClassesThat()
	        .resideInAnyPackage("com.kycox.game.engine.view..", "com.kycox.game.engine.controller..",
	                "com.kycox.game.engine.loop..", "com.kycox.game.engine.event..", "com.kycox.game.spring..",
	                "com.kycox.game.launcher..", "com.kycox.game.presentation..", "com.kycox.game.libgdx..")
	        .because("le cœur ne doit connaître ni les vues, ni les contrôleurs, ni l'assemblage : il part dans ladybug-core");

	/**
	 * Le module {@code ladybug-spring} (8.5d-3) sert aussi au futur serveur : il ne connaît ni les
	 * vues, ni les contrôleurs, ni la boucle Swing, ni le lancement du desktop, ni écran ni son.
	 */
	@ArchTest
	static final ArchRule springAssemblyDoesNotReachTheDesktop = noClasses().that()
	        .resideInAnyPackage("com.kycox.game.spring..", "com.kycox.game.engine.event..").should()
	        .dependOnClassesThat()
	        .resideInAnyPackage("com.kycox.game.engine.view..", "com.kycox.game.engine.controller..",
	                "com.kycox.game.engine.loop..", "com.kycox.game.launcher..", "com.kycox.game.presentation..", "java.awt..", "javax.swing..",
	                "javax.sound..")
	        .because("ladybug-spring est partagé avec le futur serveur : il n'a ni écran, ni son, ni manette");
}
