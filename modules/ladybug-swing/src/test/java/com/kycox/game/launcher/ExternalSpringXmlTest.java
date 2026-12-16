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
package com.kycox.game.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.kycox.game.Application;
import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ghost.Ghost;

/**
 * Test 3.3 (cas 2.3) : un XML imposé par {@code ladybug.config} remplace celui
 * du jar. Ici, une copie sans Zorg dans le groupe de fantômes.
 */
@SpringBootTest(classes = Application.class,
        properties = ConfigLocations.SPRING_XML_PROPERTY + "=classpath:test-context-without-zorg.xml")
@Tag("integration")
class ExternalSpringXmlTest {
	@Autowired
	private GhostsGroup ghostsGroup;

	@Test
	void theImposedXmlReplacesTheOneInTheJar() {
		assertThat(ghostsGroup.getGhosts()).extracting(Ghost::getName)
		        .containsExactly("Krok", "Blub", "Fizz");
	}
}
