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
package com.kycox.game.presentation;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTag;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** La présentation calcule sans dessiner : elle doit servir à Swing comme à libGDX et Android. */
@AnalyzeClasses(packages = "com.kycox.game.presentation", importOptions = ImportOption.DoNotIncludeTests.class)
@ArchTag("architecture")
class PresentationArchitectureTest {

	@ArchTest
	static final ArchRule presentationIsFreeOfFrameworks = noClasses().that()
	        .resideInAPackage("com.kycox.game.presentation..").should().dependOnClassesThat()
	        .resideInAnyPackage("org.springframework..", "java.awt..", "javax.swing..", "javax.sound..",
	                "com.badlogic..", "android..")
	        .because("elle sert à toutes les interfaces, y compris Android");
}
