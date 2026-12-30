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
package com.kycox.game.assembly;

import java.nio.file.Path;

import com.kycox.game.constant.level.file.LevelLoader;
import com.kycox.game.constant.level.generator.GeneratorSettings;
import com.kycox.game.constant.level.generator.LevelGenerator;
import com.kycox.game.maze.FileLevel;
import com.kycox.game.maze.LevelStructure;
import com.kycox.game.maze.ManageLevel;

/**
 * Les niveaux d'une partie : ceux des fichiers, puis ceux que le générateur
 * invente. Partagé par les deux assemblages.
 *
 * <p>Le dossier {@code levels/} posé dans le dossier de travail passe avant celui
 * du jar. Après le dernier fichier, la graine d'un niveau inventé est son numéro ;
 * les options {@code -Dladybug.generator.*} y ajoutent portes et cachettes (voir
 * {@link GeneratorSettings#fromSystemProperties()}).</p>
 */
public final class LevelCatalog {

	private LevelCatalog() {
	}

	/**
	 * @param workingDirectory le dossier dont le sous-dossier {@code levels} passe
	 *                         avant les niveaux livrés
	 * @return les niveaux du jeu
	 */
	public static ManageLevel load(Path workingDirectory) {
		var fileLevels = new LevelLoader(workingDirectory).loadAll().stream()
		        .<LevelStructure>map(FileLevel::new).toList();
		var settings = GeneratorSettings.fromSystemProperties();
		return new ManageLevel(fileLevels, number -> new FileLevel(LevelGenerator.generate(number, settings)));
	}
}
