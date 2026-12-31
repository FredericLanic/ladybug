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
package com.kycox.game.libgdx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kycox.game.libgdx.scene.GameSession;
import com.kycox.game.tools.GameMainConstants;

/** La boucle d'affichage, avec de faux objets libGDX et une vraie partie. */
class LadybugGameTest {
	@TempDir
	private Path directory;

	private final Canvas canvas = mock(Canvas.class);
	private long now;

	@BeforeAll
	static void loadNatives() {
		GdxNativesLoader.load();
	}

	@BeforeEach
	void useFakeDevices() {
		Gdx.input = mock(Input.class);
		Gdx.graphics = mock(Graphics.class);
		Gdx.app = mock(Application.class);
		Gdx.gl = mock(GL20.class);
		Gdx.gl20 = (GL20) Gdx.gl;
		when(Gdx.graphics.getWidth()).thenReturn(720);
		when(Gdx.graphics.getHeight()).thenReturn(768);
	}

	@AfterEach
	void forgetThem() {
		Gdx.input = null;
		Gdx.graphics = null;
		Gdx.app = null;
		Gdx.gl = null;
		Gdx.gl20 = null;
	}

	private LadybugGame game() {
		var session = new GameSession(directory, directory, new BundleMessages(Locale.FRANCE), () -> now);
		var game = new LadybugGame(session, () -> canvas);
		game.create();
		game.resize(720, 768);
		return game;
	}

	private void frames(LadybugGame game, int count) {
		for (var frame = 0; frame < count; frame++) {
			game.render();
			now += GameMainConstants.PACE * 1_000_000L;
		}
	}

	@Test
	@DisplayName("chaque image est dessinée entre l'ouverture et la fermeture du pinceau")
	void everyFrameIsDrawn() {
		var game = game();

		frames(game, 200);

		verify(canvas, atLeastOnce()).begin(any());
		verify(canvas, atLeastOnce()).text(anyString(), anyFloat(), anyFloat(), org.mockito.ArgumentMatchers.anyInt());
		verify(canvas, atLeastOnce()).end();
		game.dispose();
		verify(canvas).dispose();
	}

	@Test
	@DisplayName("Échap quitte ; Entrée et les flèches sont lues sans rien casser")
	void keysAreRead() {
		var game = game();
		when(Gdx.input.isKeyJustPressed(Keys.ESCAPE)).thenReturn(true);
		when(Gdx.input.isKeyJustPressed(Keys.ENTER)).thenReturn(true);
		when(Gdx.input.isKeyPressed(Keys.LEFT)).thenReturn(true);

		frames(game, 3);

		verify(Gdx.app, atLeastOnce()).exit();
	}

	@Test
	@DisplayName("une flèche tapée puis relâchée dans la même image compte quand même")
	void aQuickTapIsNotLost() {
		when(Gdx.input.isKeyJustPressed(Keys.DOWN)).thenReturn(true);

		assertThat(new ArrowKeys().direction()).contains(GameMainConstants.POINT_DOWN);
	}

	@Test
	@DisplayName("la dernière flèche enfoncée l'emporte ; relâchée, l'autre reprend")
	void theLastArrowPressedWins() {
		var arrows = new ArrowKeys();
		when(Gdx.input.isKeyPressed(Keys.LEFT)).thenReturn(true);
		assertThat(arrows.direction()).contains(GameMainConstants.POINT_LEFT);

		when(Gdx.input.isKeyJustPressed(Keys.UP)).thenReturn(true);
		when(Gdx.input.isKeyPressed(Keys.UP)).thenReturn(true);
		assertThat(arrows.direction()).contains(GameMainConstants.POINT_UP);

		when(Gdx.input.isKeyJustPressed(Keys.UP)).thenReturn(false);
		when(Gdx.input.isKeyPressed(Keys.UP)).thenReturn(false);
		assertThat(arrows.direction()).contains(GameMainConstants.POINT_LEFT);

		when(Gdx.input.isKeyPressed(Keys.LEFT)).thenReturn(false);
		assertThat(arrows.direction()).isEmpty();
	}
}
