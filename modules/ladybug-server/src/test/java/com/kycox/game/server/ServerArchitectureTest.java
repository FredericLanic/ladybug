/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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
package com.kycox.game.server;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.name;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.kycox.game.input.PlayerInput;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTag;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Le serveur tourne sans écran. Le desktop n'est pas une dépendance du module (le
 * compilateur le refuse déjà), mais AWT, Swing et le son font partie du JDK.
 */
@AnalyzeClasses(packages = "com.kycox.game", importOptions = ImportOption.DoNotIncludeTests.class)
@ArchTag("architecture")
class ServerArchitectureTest {

	@ArchTest
	static final ArchRule serverHasNoScreenNorSound = noClasses().should().dependOnClassesThat()
	        .resideInAnyPackage("java.awt..", "javax.swing..", "javax.sound..", "com.kycox.game.launcher..",
	                "com.kycox.game.engine.view..", "com.kycox.game.engine.loop..")
	        .because("le serveur n'a ni écran, ni carte son");

	@ArchTest
	static final ArchRule onlyControllersWritePlayerInputs = noClasses().that()
	        .resideOutsideOfPackages("com.kycox.game.engine.controller..", "com.kycox.game.input..").should()
	        .callMethodWhere(describe("PlayerInput.request(…)",
	                (JavaMethodCall call) -> call.getTargetOwner().isEquivalentTo(PlayerInput.class)
	                        && call.getName().equals("request")))
	        .because("un ordre de joueur vient d'un contrôleur, ici celui du réseau");

	@ArchTest
	static final ArchRule noPlayerCanStopTheServer = noClasses().should()
	        .callMethodWhere(target(name("programForceExit")))
	        .because("programForceExit arrête la machine virtuelle : un navigateur ne doit jamais l'obtenir");
}
