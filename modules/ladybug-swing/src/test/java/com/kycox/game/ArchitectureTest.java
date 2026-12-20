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

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.junit.ArchTag;
import java.util.Set;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.snapshot.MessageType;
import com.kycox.game.input.PlayerInput;

/**
 * Les règles d'architecture de Ladybug, vérifiées à chaque build comme des tests
 * ordinaires (étape 5 bis, ArchUnit).
 *
 * <p>ArchUnit lit le bytecode compilé et regarde qui utilise qui. Chaque règle
 * écrit noir sur blanc une décision prise aux étapes 4 et 5 : si quelqu'un la
 * contourne plus tard, le build passe au rouge en citant la classe et la ligne
 * en cause, au lieu d'une dérive silencieuse découverte des mois après.
 *
 * <p>Seul le code de production est analysé : les tests ont le droit de tout
 * manipuler (par exemple écrire directement dans un {@link PlayerInput}).
 */
@AnalyzeClasses(packages = "com.kycox.game", importOptions = { ImportOption.DoNotIncludeTests.class,
        DoNotIncludeTestJars.class })
@ArchTag("architecture")
class ArchitectureTest {

	/** Le cœur du jeu : règles, personnages, labyrinthe, entrées, photo de la partie. */
	private static final String[] GAME_CORE = { "com.kycox.game.engine.model..", "com.kycox.game.maze..",
	        "com.kycox.game.engine.score..", "com.kycox.game.body..",
	        "com.kycox.game.input..", "com.kycox.game.snapshot..", "com.kycox.game.preferences..",
	        "com.kycox.game.visibility.." };

	/** Les packages du modèle « vivant », celui que les vues ne doivent pas lire. */
	private static final String LIVE_MODEL = "com\\.kycox\\.game\\.(engine\\.(model|score)|body|maze)(\\..*)?";

	/**
	 * Exceptions assumées à la règle des vues : quatre énumérations qui servent de
	 * vocabulaire commun à la photo et aux vues. L'événement qui transporte la photo
	 * n'en fait plus partie : il a quitté le modèle en 8.5c-1 ({@code engine.event}).
	 */
	private static final Set<Class<?>> SHARED_WITH_VIEWS = Set.of(GhostColor.class, LadybugColor.class,
	        Ghost.MoveStyle.class, MessageType.class);

	/**
	 * Le cœur du jeu ne connaît ni Swing ni AWT (étape 4.1) : il tourne sans écran,
	 * dans les tests comme demain sur un serveur (étape 9, réseau).
	 */
	@ArchTest
	static final ArchRule gameCoreDoesNotKnowTheScreen = noClasses().that()
	        .resideInAnyPackage(GAME_CORE)
	        .should().dependOnClassesThat().resideInAnyPackage("java.awt..", "javax.swing..")
	        .because("le modèle doit tourner sans écran (tests, futur serveur réseau)");

	/**
	 * Les vues ne lisent que la photo de la partie (étape 4.6) : jamais le modèle,
	 * les personnages ou le labyrinthe vivants.
	 */
	@ArchTest
	static final ArchRule viewsOnlyReadTheSnapshot = noClasses().that()
	        .resideInAPackage("com.kycox.game.engine.view..")
	        .should().dependOnClassesThat(describe("appartiennent au modèle vivant",
	                (JavaClass target) -> target.getPackageName().matches(LIVE_MODEL)
	                        && SHARED_WITH_VIEWS.stream().noneMatch(target::isEquivalentTo)))
	        .because("une vue dessine la photo de la partie (GameSnapshot), elle ne lit pas le modèle");

	/**
	 * Seuls les contrôleurs (clavier, manette) écrivent les ordres des joueurs
	 * (étape 5) ; demain, le réseau s'ajoutera à cette liste.
	 */
	@ArchTest
	static final ArchRule onlyControllersWritePlayerInputs = noClasses().that()
	        .resideOutsideOfPackages("com.kycox.game.engine.controller..", "com.kycox.game.input..")
	        .should().callMethodWhere(describe("PlayerInput.request(…)",
	                (JavaMethodCall call) -> call.getTargetOwner().isEquivalentTo(PlayerInput.class)
	                        && call.getName().equals("request")))
	        .because("un ordre de joueur vient d'un clavier, d'une manette ou (plus tard) du réseau");

	/**
	 * Aucune boucle entre les grands packages (dette D29 soldée le 08/12/2026).
	 *
	 * <p>Les packages de premier niveau forment un graphe sans cycle : si un nouvel
	 * import referme une boucle (par exemple {@code body} qui importerait de
	 * nouveau {@code engine}), le build échoue tout de suite et la règle affiche le
	 * chemin de la boucle.
	 */
	@ArchTest
	static final ArchRule noCyclesBetweenTopLevelPackages = slices().matching("com.kycox.game.(*)..").should()
	        .beFreeOfCycles();

	/** Sur un poste, pas de serveur : le bureau et le futur libGDX n'en dépendent jamais. */
	@ArchTest
	static final ArchRule desktopDoesNotKnowTheServer = noClasses().should().dependOnClassesThat()
	        .resideInAPackage("com.kycox.game.server..")
	        .because("la partie sur un poste se joue sans serveur (décision du 19/12/2026)");

	/**
	 * La vue se sert de ses sous-paquets ({@code screen}, {@code fps}…), jamais
	 * l'inverse : la règle précédente ne voit que les grands packages, pas une
	 * boucle entre {@code view} et l'un d'eux.
	 */
	@ArchTest
	static final ArchRule viewSubPackagesDoNotDependOnTheView = noClasses().that()
	        .resideInAPackage("com.kycox.game.engine.view.*..").should().dependOnClassesThat()
	        .resideInAPackage("com.kycox.game.engine.view")
	        .because("view dépend de ses sous-paquets, jamais l'inverse");
}
