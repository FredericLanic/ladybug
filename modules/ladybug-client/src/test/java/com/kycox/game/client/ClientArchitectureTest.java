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
package com.kycox.game.client;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTag;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Le client reste utilisable par n'importe quelle interface : ni écran, ni Spring, ni serveur. */
@AnalyzeClasses(packages = "com.kycox.game.client", importOptions = ImportOption.DoNotIncludeTests.class)
@ArchTag("architecture")
class ClientArchitectureTest {

	@ArchTest
	static final ArchRule clientKnowsNoScreenNorServer = noClasses().should().dependOnClassesThat()
	        .resideInAnyPackage("java.awt..", "javax.swing..", "javax.sound..", "org.springframework..",
	                "com.kycox.game.server..", "com.kycox.game.engine..")
	        .because("Swing puis libGDX s'en servent, et le serveur reste de l'autre côté du réseau");
}
