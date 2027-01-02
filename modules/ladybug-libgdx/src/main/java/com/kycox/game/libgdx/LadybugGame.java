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

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.kycox.game.input.InputSource;
import com.kycox.game.libgdx.scene.GameSession;
import com.kycox.game.libgdx.scene.MutePreference;
import com.kycox.game.libgdx.scene.Scene;
import com.kycox.game.libgdx.scene.SoundOutput;
import com.kycox.game.libgdx.scene.TouchCommands;
import com.kycox.game.libgdx.scene.Vibration;
import com.kycox.game.presentation.intro.IntroMusic;

/** Le jeu vu par libGDX : à chaque image, lire les touches et le doigt, faire battre la partie et la dessiner. */
public final class LadybugGame extends ApplicationAdapter {
	private final GameSession session;
	private final ScreenKeeper screenKeeper;
	private final Platform platform;
	private final ArrowKeys arrows = new ArrowKeys();
	private final WallsCache wallsCache = new WallsCache();
	/** Prêt dès la construction : Android peut mettre en pause avant {@link #create()}. */
	private final TouchCommands touch;

	private Canvas canvas;
	private SoundOutput sounds;
	private ScenePainter painter;
	private TopViewport viewport;
	private boolean screenKeptOn;
	/** Absente quand la plate-forme n'en a pas. */
	private IntroPlayer intro;

	/** @param session la partie à jouer dans la fenêtre du PC */
	public LadybugGame(GameSession session) {
		this(session, ScreenKeeper.none());
	}

	/**
	 * @param session      la partie à jouer
	 * @param screenKeeper garde l'écran allumé pendant la partie
	 */
	public LadybugGame(GameSession session, ScreenKeeper screenKeeper) {
		this(session, screenKeeper, Platform.gdx());
	}

	LadybugGame(GameSession session, ScreenKeeper screenKeeper, Platform platform) {
		this.session = session;
		this.screenKeeper = screenKeeper;
		this.platform = platform;
		this.touch = new TouchCommands(session);
	}

	/** Ce que libGDX ne fournit qu'une fois le jeu prêt ; un test apporte de faux objets. */
	record Platform(Supplier<Canvas> canvas, Supplier<SoundOutput> sounds, Supplier<MutePreference> mute,
	        Supplier<Vibration> vibration, Supplier<Optional<IntroPainter>> intro,
	        Function<MutePreference, IntroMusic> introMusic) {

		static Platform gdx() {
			return new Platform(GdxCanvas::create, () -> new GdxSoundOutput(Gdx.audio, Gdx.files),
			        () -> new GdxMutePreference(Gdx.app.getPreferences(GdxMutePreference.PREFERENCES_NAME)),
			        () -> new GdxVibration(Gdx.input), () -> Optional.of(GdxIntroPainter.create()),
			        mute -> new GdxIntroMusic(Gdx.audio, Gdx.files, mute));
		}
	}

	@Override
	public void create() {
		canvas = platform.canvas().get();
		painter = new ScenePainter(canvas);
		sounds = platform.sounds().get();
		var mute = platform.mute().get();
		session.vibrateWith(platform.vibration().get());
		var camera = new OrthographicCamera();
		// l'axe vertical vers le bas, comme le jeu
		camera.setToOrtho(true);
		viewport = new TopViewport(camera);
		intro = platform.intro().get()
		        .map(brush -> new IntroPlayer(brush, platform.introMusic().apply(mute), () -> startTheGame(mute)))
		        .orElse(null);
		if (intro == null) {
			startTheGame(mute);
		} else {
			Gdx.input.setInputProcessor(intro);
		}
		// sur Android, la touche Retour met en pause avant de quitter
		Gdx.input.setCatchKey(Keys.BACK, true);
	}

	@Override
	public void render() {
		if (intro != null && intro.isPlaying()) {
			// le jeu se prépare derrière l'intro, sans rien commencer
			session.update();
			intro.play(Gdx.graphics.getDeltaTime(), Gdx.graphics.getBackBufferWidth(),
			        Gdx.graphics.getBackBufferHeight());
			return;
		}
		readKeys();
		session.update();
		keepScreenOnWhilePlaying();
		var scene = session.scene();
		fit(scene);
		// avant de placer la vue : dessiner dans l'image de fond la déplace
		refreshWalls(scene);
		ScreenUtils.clear(0, 0, 0, 1);
		viewport.apply();
		canvas.begin(viewport.getCamera().combined);
		canvas.drawBackground(scene.width(), scene.totalHeight());
		painter.paint(scene);
		painter.paintControls(session.touchPad().drawing());
		canvas.end();
	}

	/** Sans intro, ou à sa fin : la partie, qui bat déjà, se fait entendre et répond au joueur. */
	private void startTheGame(MutePreference mute) {
		session.audio().connect(sounds, mute);
		listenToThePlayer();
	}

	private void listenToThePlayer() {
		Gdx.input.setInputProcessor(new TouchInput(touch, viewport));
	}

	@Override
	public void resize(int width, int height) {
		viewport.update(width, height, true);
		session.touchPad().layout(viewport.getWorldWidth(), viewport.gameHeight(), viewport.getWorldHeight());
	}

	/** Appel, veille, retour à l'accueil, fenêtre réduite : la partie attend un toucher ou Entrée. */
	@Override
	public void pause() {
		session.pause();
		touch.cancel();
		if (intro != null) {
			intro.silence();
		}
	}

	/** Retour au premier plan : l'image des murs a pu être effacée. */
	@Override
	public void resume() {
		wallsCache.invalidate();
	}

	@Override
	public void dispose() {
		// fermé sans avoir été prêt, il n'y a encore rien à libérer
		if (intro != null) {
			intro.dispose();
		}
		if (canvas != null) {
			canvas.dispose();
			sounds.dispose();
		}
	}

	private void refreshWalls(Scene scene) {
		var pixelWidth = HdpiUtils.toBackBufferX(viewport.getScreenWidth());
		wallsCache.refresh(scene.walls(), pixelWidth, () -> canvas.recordBackground(scene.width(), scene.totalHeight(),
		        pixelWidth, () -> painter.paintWalls(scene.walls())));
	}

	private void readKeys() {
		arrows.direction().ifPresent(direction -> session.turn(direction, InputSource.KEYBOARD_ARROWS));
		if (Gdx.input.isKeyJustPressed(Keys.ENTER)) {
			session.confirm();
		}
		if (Gdx.input.isKeyJustPressed(Keys.BACK)) {
			back();
		}
		if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
			Gdx.app.exit();
		}
	}

	/** Retour met d'abord en pause une partie en cours ; sinon il quitte. */
	private void back() {
		if (session.isPlaying() && !session.isPaused()) {
			pause();
		} else {
			Gdx.app.exit();
		}
	}

	/** Ne prévient l'écran que lorsque la partie commence, s'arrête ou fait une pause. */
	private void keepScreenOnWhilePlaying() {
		var playing = session.isPlaying() && !session.isPaused();
		if (playing == screenKeptOn) {
			return;
		}
		screenKeptOn = playing;
		if (playing) {
			screenKeeper.keepOn();
		} else {
			screenKeeper.release();
		}
	}

	/** Suit la taille du labyrinthe, bandeau compris. */
	private void fit(Scene scene) {
		if (!viewport.showsGame(scene.width(), scene.totalHeight())) {
			viewport.showGame(scene.width(), scene.totalHeight());
			resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
		}
	}
}
