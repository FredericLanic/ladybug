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
package com.kycox.game.engine.view;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.io.Serial;

import javax.swing.*;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationListener;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.controller.KeyboardController;
import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.view.fps.FirstPersonView;
import com.kycox.game.engine.view.fps.FpsMinimap;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.images.GameFont;
import com.kycox.game.engine.view.ladybug.LadybugDyingView;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.engine.view.map.HiddenZoneMask;
import com.kycox.game.engine.view.map.LampVeil;
import com.kycox.game.engine.view.map.MazeTheme;
import com.kycox.game.engine.view.map.ScreenBlockView;
import com.kycox.game.engine.view.screen.ProtectionBlink;
import com.kycox.game.engine.view.screen.BodiesDrawing;
import com.kycox.game.engine.view.screen.CenteredText;
import com.kycox.game.engine.view.screen.ChaseStrip;
import com.kycox.game.engine.view.screen.CharacterViews;
import com.kycox.game.engine.view.screen.GamePopups;
import com.kycox.game.engine.view.screen.GameScreen;
import com.kycox.game.engine.view.screen.GameScreens;
import com.kycox.game.engine.view.screen.NewLifeEffect;
import com.kycox.game.engine.view.screen.ScreenFrame;
import com.kycox.game.engine.view.screen.ScreenMessages;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.CopyFeedback;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuChase;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Perception;
import com.kycox.game.visibility.VisibilityRule;

/**
 * La zone de jeu : elle reçoit la photo de chaque battement et dessine le
 * labyrinthe, puis l'écran de l'état du jeu (ou la vue à la première personne).
 */
@GuiComponent
public class CentralView extends JPanel implements ApplicationListener<EventGameModel> {
	@Serial
	private static final long serialVersionUID = 1L;
	/**
	 * Période du réveil qui redessine la poursuite du menu : sous Windows, 10 ms donnent un réveil toutes les 15 à
	 * 16 ms, soit une soixantaine d'images par seconde, alors que 16 ms en donneraient toutes les 31.
	 */
	private static final int ANIMATION_PERIOD_MILLIS = 10;
	/**
	 * La photo du dernier battement (4.6) : la vue ne voit jamais le modèle
	 * vivant. {@code null} avant le premier battement.
	 */
	private transient GameSnapshot snapshot;
	private final transient KeyboardController keyboardController;
	private final transient ScreenBlockView screenBlockView;
	/** Réglages de ce poste (aide, manette, debug), lus sans passer par le modèle (4.5). */
	private final transient LocalPreferences localPreferences;
	/** Voile du mode lampe (7E-3). */
	private final transient LampVeil lampVeil;
	private final transient HiddenZoneMask hiddenZoneMask = new HiddenZoneMask();
	private final transient NewLifeEffect newLifeEffect = new NewLifeEffect();
	private final transient ProtectionBlink protectionBlink = new ProtectionBlink();
	/** Prototype FPS : le labyrinthe vu des yeux de Ladybug. */
	private final transient FirstPersonView firstPersonView;
	/** Les écrans de la vue, un par état du jeu (pattern Strategy). */
	private final transient GameScreens screens;
	/** Les zones où la souris agit, déclarées par l'écran à chaque dessin. */
	private final transient ClickZones clickZones = new ClickZones();
	private final transient Timer animationTimer = new Timer(ANIMATION_PERIOD_MILLIS, event -> repaintIfAnimated());

	@Autowired
	public CentralView(GhostView ghostView, KeyboardController keyboardController, LadybugDyingView ladybugDyingView,
	        LadybugView ladybugView, ScreenBlockView screenBlockView, LadybugMessagesBundle ladybugMessagesBundle,
	        LocalPreferences localPreferences, MazeTheme mazeTheme, LampVeil lampVeil, DesktopMenu menu, LocalRoom room,
	        ClientMode mode) {
		this(ghostView, keyboardController, ladybugDyingView, ladybugView, screenBlockView, ladybugMessagesBundle,
		        localPreferences, mazeTheme, lampVeil, menu, room, mode,
		        new ChaseStrip(ladybugView, new MenuChase(), System::currentTimeMillis),
		        new CopyFeedback(new SwingClipboard(), System::currentTimeMillis));
	}

	/**
	 * @param chaseStrip   la poursuite du menu ; passée en paramètre pour que les tests fixent son horloge
	 * @param copyFeedback les boutons « copier » de la salle en ligne, avec leur presse-papiers et leur horloge
	 */
	public CentralView(GhostView ghostView, KeyboardController keyboardController, LadybugDyingView ladybugDyingView,
	        LadybugView ladybugView, ScreenBlockView screenBlockView, LadybugMessagesBundle ladybugMessagesBundle,
	        LocalPreferences localPreferences, MazeTheme mazeTheme, LampVeil lampVeil, DesktopMenu menu, LocalRoom room,
	        ClientMode mode, ChaseStrip chaseStrip, CopyFeedback copyFeedback) {
		this.lampVeil = lampVeil;
		this.localPreferences = localPreferences;
		this.keyboardController = keyboardController;
		this.screenBlockView = screenBlockView;
		this.firstPersonView = new FirstPersonView(localPreferences, new FpsMinimap(screenBlockView));
		var messages = new ScreenMessages(ladybugMessagesBundle);
		var centeredText = new CenteredText(GameFont.PACFONT.getDefaultFont(), this::getFontMetrics);
		var popups = new GamePopups(newLifeEffect, messages, mazeTheme, this::getFontMetrics);
		this.screens = new GameScreens(new CharacterViews(ghostView, ladybugView, ladybugDyingView),
		        new BodiesDrawing(ghostView, lampVeil, localPreferences, protectionBlink), centeredText, messages, popups,
		        localPreferences, menu, room, mode, chaseStrip, clickZones, copyFeedback,
		        keyboardController::toggleSound);
		listenToTheMouse();
	}

	/**
	 * Dessine la vue : le cadre commun (labyrinthe, zones cachées) et, au milieu,
	 * l'écran de l'état du jeu, donné par {@link GameScreens} (pattern Strategy,
	 * comme les actions du modèle). Les états sans écran à eux montrent la partie.
	 */
	private void draw(Graphics g) {
		var g2d = (Graphics2D) g;
		clickZones.clear();
		// prototype FPS : en pleine partie, la vue à la première personne remplace la vue du dessus
		if (localPreferences.isFpsView() && snapshot.is(GameStatus.IN_GAME) && snapshot.allowsFirstPersonView()) {
			firstPersonView.draw(g2d, snapshot, getWidth(), getHeight());
			return;
		}
		// la zone de jeu est faite pour le labyrinthe le plus large (7F) : un plus étroit y est centré
		g2d.translate(areaLeft(), 0);
		var screen = currentScreen();
		var withMaze = screen.showsMaze();
		if (withMaze) {
			drawMaze(g2d);
		}
		screen.draw(g2d, frame());
		if (withMaze) {
			drawHiddenZones(g2d);
		}
	}

	/** En debug, les cases des zones cachées sont cerclées de rouge (chemins cachés). */
	private void drawHiddenZones(Graphics2D g2d) {
		if (localPreferences.isDebugMode()) {
			hiddenZoneMask.drawDebugOutlines(g2d, snapshot.maze());
		}
	}

	/** Durée de l'effet « vie gagnée » (celle du son), en millisecondes. */
	public void setDurationLadybugNewLife(long millis) {
		newLifeEffect.setDuration(millis);
	}

	private GameScreen currentScreen() {
		return screens.screenFor(snapshot.status());
	}

	/**
	 * Le bord gauche de la zone de dessin de l'écran : celle du labyrinthe, que la zone de jeu (faite pour le plus
	 * large) centre, ou toute la fenêtre pour un écran sans labyrinthe, qui commence au bord.
	 */
	private int areaLeft() {
		return Math.max(0, (getWidth() - frame().width()) / 2);
	}

	/** La souris bouge : la zone qui est dessous réagit, et le curseur devient une main. */
	void mouseMovedTo(int windowX, int windowY) {
		var overAZone = snapshot != null && clickZones.hover(windowX - areaLeft(), windowY);
		setCursor(Cursor.getPredefinedCursor(overAZone ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
	}

	/** Un clic : la zone qui est dessous agit. */
	void mousePressedAt(int windowX, int windowY) {
		if (snapshot != null) {
			clickZones.click(windowX - areaLeft(), windowY);
		}
	}

	private void listenToTheMouse() {
		addMouseMotionListener(new MouseMotionAdapter() {
			@Override
			public void mouseMoved(MouseEvent event) {
				mouseMovedTo(event.getX(), event.getY());
			}
		});
		addMouseListener(new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent event) {
				if (SwingUtilities.isLeftMouseButton(event)) {
					mousePressedAt(event.getX(), event.getY());
				}
			}
		});
	}

	/** La zone de dessin de l'écran courant : celle du labyrinthe, ou toute la fenêtre pour un écran qui s'en passe. */
	private ScreenFrame frame() {
		return currentScreen().showsMaze() ? mazeFrame() : ScreenFrame.inWindow(snapshot, this, getWidth(), getHeight());
	}

	private ScreenFrame mazeFrame() {
		return new ScreenFrame(snapshot, this);
	}

	/** Largeur du labyrinthe en pixels. */
	private int widthInPixels() {
		return mazeFrame().width();
	}

	/** Hauteur du labyrinthe en pixels. */
	private int heightInPixels() {
		return mazeFrame().height();
	}

	/** Le labyrinthe : ses murs, puis ce qui en cache une partie. */
	private void drawMaze(Graphics2D g2d) {
		drawWalls(g2d);
		var visibility = VisibilityRule.of(snapshot, Perception.STANDARD);
		drawHiddenCells(g2d, visibility);
		drawLampVeil(g2d, visibility);
	}

	private void drawWalls(Graphics2D g2d) {
		if (!newLifeEffect.isWallHighlightOn()) {
			// image des murs gardée d'un battement à l'autre (7E-2)
			screenBlockView.displayWholeMaze(g2d, snapshot.maze(), snapshot.levelRendering());
		} else if (screenBlockView.usesTubeWalls(snapshot.levelRendering())) {
			// effet doré, murs en tube : l'image des murs est dorée d'un seul bloc
			screenBlockView.displayWholeMazeGolden(g2d, snapshot.maze(), snapshot.levelRendering());
		} else {
			drawGoldenWallsBlockByBlock(g2d);
		}
	}

	/** Effet doré : murs dessinés case par case, teintés d'or. */
	private void drawGoldenWallsBlockByBlock(Graphics2D g2d) {
		for (var y = 0; y < heightInPixels(); y += GameMainConstants.BLOCK_SIZE) {
			for (var x = 0; x < widthInPixels(); x += GameMainConstants.BLOCK_SIZE) {
				screenBlockView.display(g2d, snapshot.maze(), snapshot.levelRendering(), x, y, true);
			}
		}
	}

	/** Zones cachées : dessinées comme des murs, révélées autour d'un personnage qui y est (chemins cachés). */
	private void drawHiddenCells(Graphics2D g2d, VisibilityRule visibility) {
		var hiddenCells = snapshot.maze().hiddenCells();
		screenBlockView.displayRevealed(g2d, snapshot.maze(), snapshot.levelRendering(),
		        visibility.revealedHiddenCells(hiddenCells), visibility.hiddenZoneObserverCentres(hiddenCells),
		        visibility.hiddenZoneVisionRadiusInPixels());
	}

	/** Mode lampe : voile noir percé d'un cercle en dégradé autour de chaque observateur (7E-3). */
	private void drawLampVeil(Graphics2D g2d, VisibilityRule visibility) {
		if (!visibility.isEverythingVisible()) {
			lampVeil.draw(g2d, widthInPixels(), heightInPixels(), visibility.observers(),
			        visibility.lightRadiusInPixels());
		}
	}

	@PostConstruct
	public void init() {
		setFocusable(true);
		setBackground(Color.black);
		addKeyListener(keyboardController);
		animationTimer.start();
	}

	/** Entre deux battements, seule la poursuite du menu bouge : le reste du temps, rien à redessiner. */
	void repaintIfAnimated() {
		if (snapshot != null && currentScreen().showsChase()) {
			repaint(ChaseStrip.areaIn(frame()));
		}
	}

	@Override
	public void paintComponent(Graphics g) {
		super.paintComponent(g);
		// avant le premier battement, le modèle n'est pas encore connu : fond noir seul.
		// Une exception ici interromprait tout le dessin de la fenêtre, et les zones
		// qui ne se redessinent jamais (haut, droite) resteraient blanches (4.1)
		if (snapshot != null) {
			draw(g);
		}
	}

	@Override
	public void onApplicationEvent(EventGameModel event) {
		snapshot = event.getSnapshot();
		newLifeEffect.beat(snapshot.playerLadybug().map(LadybugSnapshot::newLife).orElse(false));
		protectionBlink.beat();
		repaint();
	}
}
