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
package com.kycox.game.libgdx;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTag;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Le module libGDX commun doit tourner sur Android comme sur PC. */
@AnalyzeClasses(packages = "com.kycox.game.libgdx", importOptions = ImportOption.DoNotIncludeTests.class)
@ArchTag("architecture")
class LibgdxArchitectureTest {

	@ArchTest
	static final ArchRule isFreeOfSpringDesktopAndPlatforms = noClasses().should().dependOnClassesThat()
	        .resideInAnyPackage("org.springframework..", "java.awt..", "javax.swing..", "javax.sound..",
	                "com.badlogic.gdx.backends..", "org.lwjgl..", "android..")
	        .because("ce module est commun au PC et à Android : chaque lanceur apporte sa plate-forme");

	@ArchTest
	static final ArchRule theSceneIsComputedWithoutLibgdx = noClasses().that().resideInAPackage("..libgdx.scene..")
	        .should().dependOnClassesThat().resideInAPackage("com.badlogic..")
	        .because("la scène se calcule et se teste sans libGDX ; seul le dessin le connaît");

	/** La racine du module est une tranche à part entière : une boucle avec {@code scene} se verrait. */
	@ArchTest
	static final ArchRule packagesHaveNoCycle = slices().matching("com.kycox.game.(**)").should().beFreeOfCycles();
}
