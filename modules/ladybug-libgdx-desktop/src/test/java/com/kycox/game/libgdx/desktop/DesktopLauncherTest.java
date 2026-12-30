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
package com.kycox.game.libgdx.desktop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.libgdx.LadybugGame;

class DesktopLauncherTest {
	@TempDir
	private Path directory;

	@Test
	@DisplayName("le lanceur crée le dossier de sauvegarde et ouvre la fenêtre avec le jeu")
	void theWindowOpensWithTheGame() {
		var opened = new ArrayList<Object>();
		var saves = directory.resolve("saves");

		DesktopLauncher.launch(saves, (game, configuration) -> opened.add(game));

		assertThat(saves).isDirectory();
		assertThat(opened).singleElement().isInstanceOf(LadybugGame.class);
	}

	@Test
	@DisplayName("un dossier impossible à créer est signalé")
	void aSaveFolderThatCannotBeCreatedIsReported() throws IOException {
		var file = Files.createFile(directory.resolve("file"));

		assertThatThrownBy(() -> DesktopLauncher.launch(file, (game, configuration) -> {
		})).isInstanceOf(UncheckedIOException.class).hasMessageContaining("save folder");
	}
}
