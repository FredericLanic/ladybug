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
package com.kycox.game.protocol;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTag;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Le protocole reste indépendant de toute application. Swing et AWT font partie du
 * JDK : le pom ne les empêche pas, d'où cette règle. Le desktop, lui, n'est pas une
 * dépendance du module : le compilateur le refuse déjà.
 */
@AnalyzeClasses(packages = "com.kycox.game.protocol", importOptions = ImportOption.DoNotIncludeTests.class)
@ArchTag("architecture")
class ProtocolArchitectureTest {

	@ArchTest
	static final ArchRule protocolDoesNotKnowAnyApplication = noClasses().should().dependOnClassesThat()
	        .resideInAnyPackage("java.awt..", "javax.swing..", "javax.sound..", "org.springframework..")
	        .because("le serveur et d'autres clients utilisent le protocole sans écran ni Spring");
}
