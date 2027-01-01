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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.BiConsumer;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.kycox.game.libgdx.BundleMessages;
import com.kycox.game.libgdx.LadybugGame;
import com.kycox.game.libgdx.scene.GameSession;

/** Ouvre la fenêtre du jeu libGDX sur Windows et Mac. */
public final class DesktopLauncher {
	private static final String TITLE = "C'hoari Ladybug";
	private static final String SAVE_FOLDER = ".choari-ladybug";
	private static final int WINDOW_WIDTH = 720;
	private static final int WINDOW_HEIGHT = 768;
	private static final int FRAMES_PER_SECOND = 60;

	private DesktopLauncher() {
	}

	public static void main(String[] args) {
		launch(Path.of(System.getProperty("user.home"), SAVE_FOLDER), Lwjgl3Application::new);
	}

	static void launch(Path saveDirectory,
	        BiConsumer<ApplicationListener, Lwjgl3ApplicationConfiguration> window) {
		createDirectories(saveDirectory);
		var session = new GameSession(saveDirectory, Path.of(System.getProperty("user.dir")),
		        new BundleMessages(Locale.getDefault()), System::nanoTime);
		window.accept(new LadybugGame(session), configuration());
	}

	private static Lwjgl3ApplicationConfiguration configuration() {
		var configuration = new Lwjgl3ApplicationConfiguration();
		configuration.setTitle(TITLE);
		configuration.setWindowedMode(WINDOW_WIDTH, WINDOW_HEIGHT);
		configuration.useVsync(true);
		// le pochoir et le lissage dont l'intro a besoin
		configuration.setBackBufferConfig(8, 8, 8, 8, 16, 8, 4);
		configuration.setForegroundFPS(FRAMES_PER_SECOND);
		return configuration;
	}

	private static void createDirectories(Path directory) {
		try {
			Files.createDirectories(directory);
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot create the save folder " + directory, e);
		}
	}
}
