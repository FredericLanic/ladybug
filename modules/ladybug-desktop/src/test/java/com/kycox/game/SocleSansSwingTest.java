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
package com.kycox.game;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTag;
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
@ArchTag("architecture")
class SocleSansSwingTest {

	@ArchTest
	static final ArchRule socleSansSwingNiAwt = noClasses().should().dependOnClassesThat()
	        .resideInAnyPackage("javax.swing..", "java.awt..");
}
