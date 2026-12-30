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

import com.kycox.game.presentation.MazeOutline;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Assemblage Spring des classes de {@code ladybug-presentation}, qui ne connaissent pas Spring,
 * avec la fenêtre seulement.
 */
@Configuration
@Profile(GuiComponent.PROFILE)
public class PresentationConfiguration {

	@Bean
	public MazeOutline mazeOutline() {
		return new MazeOutline();
	}
}
