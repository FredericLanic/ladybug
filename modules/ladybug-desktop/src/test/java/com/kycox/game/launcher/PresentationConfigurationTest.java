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
package com.kycox.game.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import com.kycox.game.presentation.MazeOutline;

/** Tests de {@link PresentationConfiguration}. */
@Tag("integration")
class PresentationConfigurationTest {

	private static int outlinesWith(String... profiles) {
		try (var context = new AnnotationConfigApplicationContext()) {
			context.getEnvironment().setActiveProfiles(profiles);
			context.register(PresentationConfiguration.class);
			context.refresh();
			return context.getBeanNamesForType(MazeOutline.class).length;
		}
	}

	@Test
	@DisplayName("avec la fenêtre, le contour des murs est un bean ; sans elle, non")
	void theOutlineExistsWithTheWindowOnly() {
		assertThat(outlinesWith(GuiComponent.PROFILE)).isOne();
		assertThat(outlinesWith()).isZero();
	}
}
