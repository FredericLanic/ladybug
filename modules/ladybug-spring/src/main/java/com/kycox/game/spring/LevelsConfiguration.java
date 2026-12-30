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
package com.kycox.game.spring;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.kycox.game.assembly.LevelCatalog;
import com.kycox.game.maze.ManageLevel;
import com.kycox.game.maze.repo.LevelRepository;

/**
 * Assemblage Spring des niveaux (étape 8.5c-3) : fournit au jeu les niveaux de
 * {@link LevelCatalog}, les mêmes que l'assemblage sans Spring.
 *
 * <p>Fournit aussi le {@link LevelRepository} : son dossier de sauvegarde vient de
 * la propriété {@code ladybug.save.dir}, lue ici pour que le cœur ne dépende pas de
 * Spring.</p>
 */
@Configuration
public class LevelsConfiguration {
	@Bean
	public ManageLevel manageLevel() {
		return LevelCatalog.load(Path.of(""));
	}

	/**
	 * La sauvegarde du dernier niveau atteint.
	 *
	 * @param saveDirectory le dossier de sauvegarde ({@code ladybug.save.dir}), vide pour le dossier temporaire
	 * @return le dépôt du dernier niveau
	 */
	@Bean
	public LevelRepository levelRepository(@Value("${ladybug.save.dir:}") String saveDirectory) {
		return new LevelRepository(saveDirectory);
	}
}
