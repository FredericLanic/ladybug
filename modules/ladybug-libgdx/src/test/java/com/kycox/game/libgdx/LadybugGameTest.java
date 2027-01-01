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
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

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
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.libgdx.scene.GameSession;
import com.kycox.game.libgdx.scene.MutePreference;
import com.kycox.game.libgdx.scene.SoundOutput;
import com.kycox.game.libgdx.scene.TouchCommands;
import com.kycox.game.libgdx.scene.Vibration;
import com.kycox.game.presentation.intro.IntroMusic;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.GameRandom;

/** La boucle d'affichage, avec de faux objets libGDX et une vraie partie. */
class LadybugGameTest {
	@TempDir
	private Path directory;

	/** Plus qu'il n'en faut pour perdre toutes les vies sans toucher aux flèches. */
	private static final int MOST_FRAMES_OF_A_LOST_GAME = 40_000;
	/** Assez de battements pour que la présentation tire sa musique. */
	private static final int MANY_BEATS = 3_000;

	private final Canvas canvas = mock(Canvas.class);
	private final ScreenKeeper screenKeeper = mock(ScreenKeeper.class);
	private SoundOutput sounds = mock(SoundOutput.class);
	private final Vibration vibration = mock(Vibration.class);
	private final IntroMusic introMusic = mock(IntroMusic.class);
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
		useWindowSize();
	}

	@AfterEach
	void forgetThem() {
		Gdx.input = null;
		Gdx.graphics = null;
		Gdx.app = null;
		Gdx.gl = null;
		Gdx.gl20 = null;
	}

	/** Des faux sans mémoire : une partie entière leur ferait retenir des millions d'appels. */
	private void forgetEveryCall() {
		Gdx.input = mock(Input.class, withSettings().stubOnly());
		Gdx.graphics = mock(Graphics.class, withSettings().stubOnly());
		Gdx.gl = mock(GL20.class, withSettings().stubOnly());
		Gdx.gl20 = (GL20) Gdx.gl;
		sounds = mock(SoundOutput.class, withSettings().stubOnly());
		useWindowSize();
	}

	private void useWindowSize() {
		when(Gdx.graphics.getWidth()).thenReturn(720);
		when(Gdx.graphics.getHeight()).thenReturn(768);
	}

	private boolean isReleased() {
		return mockingDetails(screenKeeper).getInvocations().stream()
		        .anyMatch(invocation -> invocation.getMethod().getName().equals("release"));
	}

	private LadybugGame game() {
		return game(canvas);
	}

	private LadybugGame game(Canvas drawnOn) {
		var session = new GameSession(directory, directory, new BundleMessages(Locale.FRANCE), () -> now);
		var game = new LadybugGame(session, screenKeeper, platform(drawnOn));
		game.create();
		game.resize(720, 768);
		return game;
	}

	private LadybugGame.Platform platform(Canvas drawnOn) {
		return platform(drawnOn, Optional.empty());
	}

	private LadybugGame.Platform platform(Canvas drawnOn, Optional<IntroPainter> intro) {
		return new LadybugGame.Platform(() -> drawnOn, () -> sounds, MutePreference::forgetful, () -> vibration,
		        () -> intro, mute -> introMusic);
	}

	private void frames(LadybugGame game, int count) {
		for (var frame = 0; frame < count; frame++) {
			game.render();
			now += GameMainConstants.PACE * 1_000_000L;
		}
	}

	/** Le jeu attend sur son écran d'accueil, puis le joueur appuie sur Entrée. */
	private void startAGame(LadybugGame game) {
		frames(game, 200);
		when(Gdx.input.isKeyJustPressed(Keys.ENTER)).thenReturn(true);
		frames(game, 1);
		when(Gdx.input.isKeyJustPressed(Keys.ENTER)).thenReturn(false);
		frames(game, 200);
	}

	@Test
	@DisplayName("l'intro passe d'abord : le jeu n'est dessiné qu'après elle")
	void theIntroComesFirst() {
		var intro = mock(IntroPainter.class);
		var session = new GameSession(directory, directory, new BundleMessages(Locale.FRANCE), () -> now);
		var game = new LadybugGame(session, screenKeeper, platform(canvas, Optional.of(intro)));
		game.create();
		game.resize(720, 768);

		frames(game, 1);

		verify(intro).paint(any(), anyInt(), anyInt());
		verify(canvas, never()).begin(any());
		game.dispose();
		verify(intro).dispose();
	}

	@Test
	@DisplayName("pendant l'intro, aucun son du jeu ne part : la musique du menu attend la fin")
	void theGameStaysSilentBehindTheIntro() {
		var previousSeed = GameRandom.getSeed();
		GameRandom.reseed(1);
		try {
			var game = gameWithIntro();

			frames(game, MANY_BEATS);
			verifyNoInteractions(sounds);

			when(Gdx.graphics.getDeltaTime()).thenReturn(1f);
			frames(game, MANY_BEATS);
			verify(sounds, atLeastOnce()).play(Sounds.MENU_MUSIC);
		} finally {
			GameRandom.reseed(previousSeed);
		}
	}

	@Test
	@DisplayName("mise en arrière-plan pendant l'intro, sa musique se tait")
	void pausingDuringTheIntroStopsItsMusic() {
		var game = gameWithIntro();
		frames(game, 1);

		game.pause();

		verify(introMusic).stop();
	}

	private LadybugGame gameWithIntro() {
		var session = new GameSession(directory, directory, new BundleMessages(Locale.FRANCE), () -> now);
		var game = new LadybugGame(session, screenKeeper, platform(canvas, Optional.of(mock(IntroPainter.class))));
		game.create();
		game.resize(720, 768);
		return game;
	}

	@Test
	@DisplayName("chaque image est dessinée entre l'ouverture et la fermeture du pinceau")
	void everyFrameIsDrawn() {
		var game = game();

		frames(game, 200);

		verify(canvas, atLeastOnce()).begin(any());
		verify(canvas, atLeastOnce()).text(any());
		verify(canvas, atLeastOnce()).end();
		game.dispose();
		verify(canvas).dispose();
		verify(sounds).dispose();
	}

	@Test
	@DisplayName("l'écran reste allumé pendant la partie, et seulement pendant elle")
	void theScreenStaysOnDuringTheGameOnly() {
		forgetEveryCall();
		var game = game(mock(Canvas.class, withSettings().stubOnly()));

		startAGame(game);

		verify(screenKeeper, times(1)).keepOn();
		verify(screenKeeper, never()).release();

		// sans ordre, les fantômes finissent par prendre toutes les vies
		for (var frame = 0; frame < MOST_FRAMES_OF_A_LOST_GAME && !isReleased(); frame++) {
			frames(game, 1);
		}

		verify(screenKeeper, times(1)).keepOn();
		verify(screenKeeper, times(1)).release();
		// les trois vies perdues ont chacune fait vibrer
		verify(vibration, times(3)).buzz();
	}

	@Test
	@DisplayName("sur un écran à encoche, le jeu est dessiné en haut, sous elle")
	void theGameIsDrawnUnderTheNotch() {
		when(Gdx.graphics.getHeight()).thenReturn(1600);
		when(Gdx.graphics.getBackBufferWidth()).thenReturn(720);
		when(Gdx.graphics.getBackBufferHeight()).thenReturn(1600);
		when(Gdx.graphics.getSafeInsetTop()).thenReturn(43);
		var game = game();
		game.resize(720, 1600);

		frames(game, 1);

		verify(Gdx.gl, atLeastOnce()).glViewport(0, 0, 720, 1600 - 43);
	}

	@Test
	@DisplayName("sans rien à demander à l'écran, comme sur PC, les appels ne font rien")
	void aScreenWithNothingToDo() {
		var none = ScreenKeeper.none();

		assertThatCode(() -> {
			none.keepOn();
			none.release();
		}).doesNotThrowAnyException();
	}

	@Test
	@DisplayName("le premier doigt dirige, les autres sont ignorés")
	void onlyTheFirstFingerCounts() {
		var session = new GameSession(directory, directory, new BundleMessages(Locale.FRANCE), () -> now);
		var commands = mock(TouchCommands.class, withSettings().useConstructor(session));
		var viewport = new TopViewport(new OrthographicCamera());
		var input = new TouchInput(commands, viewport);

		input.touchDown(10, 20, 1, 0);
		input.touchDragged(10, 20, 1);
		input.touchUp(10, 20, 1, 0);
		verifyNoInteractions(commands);

		input.touchDown(10, 20, 0, 0);
		input.touchDragged(30, 20, 0);
		input.touchUp(30, 20, 0, 0);
		input.touchCancelled(30, 20, 0, 0);

		verify(commands).press(any());
		verify(commands).drag(any());
		verify(commands).release();
		verify(commands).cancel();
	}

	@Test
	@DisplayName("mis en arrière-plan, le jeu se met en pause et rend l'écran ; Entrée le reprend")
	void leavingTheGamePausesIt() {
		var game = game();
		startAGame(game);

		game.pause();
		frames(game, 1);
		verify(screenKeeper).release();

		when(Gdx.input.isKeyJustPressed(Keys.ENTER)).thenReturn(true);
		frames(game, 1);
		verify(screenKeeper, times(2)).keepOn();
	}

	@Test
	@DisplayName("lancé écran éteint, le jeu peut être mis en pause puis fermé avant d'être prêt")
	void pausedAndClosedBeforeBeingReady() {
		var session = new GameSession(directory, directory, new BundleMessages(Locale.FRANCE), () -> now);
		var game = new LadybugGame(session, screenKeeper, platform(canvas));

		assertThatCode(() -> {
			game.pause();
			game.resume();
			game.dispose();
		}).doesNotThrowAnyException();
	}

	@Test
	@DisplayName("les murs sont dessinés une fois, puis recopiés ; au retour dans le jeu ils sont refaits")
	void theWallsAreDrawnOnce() {
		var game = game();

		frames(game, 2);
		verify(canvas, times(1)).recordBackground(anyFloat(), anyFloat(), anyInt(), any());
		verify(canvas, times(2)).drawBackground(anyFloat(), anyFloat());

		game.resume();
		frames(game, 1);
		verify(canvas, times(2)).recordBackground(anyFloat(), anyFloat(), anyInt(), any());
	}

	@Test
	@DisplayName("Retour met en pause, puis quitte")
	void backPausesThenLeaves() {
		var game = game();
		startAGame(game);
		when(Gdx.input.isKeyJustPressed(Keys.BACK)).thenReturn(true);

		frames(game, 1);
		verify(Gdx.app, never()).exit();

		frames(game, 1);
		verify(Gdx.app).exit();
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
