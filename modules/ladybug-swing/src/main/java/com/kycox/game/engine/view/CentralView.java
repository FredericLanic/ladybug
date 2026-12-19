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
import java.io.Serial;
import java.util.List;
import java.util.stream.IntStream;

import javax.swing.*;

import jakarta.annotation.PostConstruct;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.engine.controller.KeyboardController;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.view.fps.FpsCamera;
import com.kycox.game.engine.view.fps.FpsRenderer;
import com.kycox.game.engine.view.fps.FpsSprites;
import com.kycox.game.engine.view.ghost.GhostPalette;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.ghost.GhostsBodyImages;
import com.kycox.game.engine.view.images.GameFont;
import com.kycox.game.engine.view.ladybug.LadybugCommun;
import com.kycox.game.engine.view.ladybug.LadybugDyingView;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.engine.view.map.HiddenZoneMask;
import com.kycox.game.engine.view.map.LampVeil;
import com.kycox.game.engine.view.map.MazeTheme;
import com.kycox.game.engine.view.map.ScreenBlockView;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.ScoreMessageSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Perception;
import com.kycox.game.tools.Utils;
import com.kycox.game.visibility.VisibilityRule;

@GuiComponent
public class CentralView extends JPanel implements ApplicationListener<EventGameModel> {
	private static final Logger logger = LoggerFactory.getLogger(CentralView.class);
	@Serial
	private static final long serialVersionUID = 1L;
	private final Font defaultFont = GameFont.PACFONT.getDefaultFont();
	private final Font scoreFont = new Font("CrackMan", Font.BOLD, 14);
	/** Durée de l'effet « vie gagnée » (celle du son), en millisecondes. */
	@Setter
	private long durationLadybugNewLife;
	/**
	 * Battements restants de l'effet « vie gagnée » (murs dorés qui clignotent,
	 * texte « +1 VIE »). Décompté à la réception de chaque photo, et non au
	 * dessin : le signal « vie gagnée » ne dure qu'un battement et pouvait tomber
	 * entre deux dessins (D25).
	 */
	private long newLifeBeatsLeft;
	/** Durée totale de l'effet en cours, en battements. */
	private long newLifeTotalBeats;
	/** Les murs restent dorés 4 battements, puis normaux 4 battements, etc. */
	private static final int BLINK_BEATS = 4;
	/** Prototype FPS : largeur du plan, en part de la largeur de l'écran, avec un plafond en pixels. */
	private static final double FPS_MINIMAP_WIDTH_RATIO = 0.28;
	private static final double FPS_MINIMAP_MAX_WIDTH = 320;
	/** Prototype FPS : distance du plan au bord de l'écran, en pixels. */
	private static final int FPS_MINIMAP_MARGIN = 12;
	/** Écran d'accueil : écart entre deux fantômes, en cases. */
	private static final int PRESENTATION_GHOST_SPACING_IN_BLOCKS = 2;
	/** Écran d'accueil : largeur de la rangée de fantômes, en cases (4 fantômes séparés d'une case). */
	private static final int PRESENTATION_ROW_WIDTH_IN_BLOCKS = 7;
	/** Prototype FPS : Ladybug sur le plan, en bleu vif (les fantômes sont rouge, rose, orange, cyan ou blancs). */
	static final Color FPS_MINIMAP_LADYBUG = new Color(30, 144, 255);
	/** Trait pointillé entre un fantôme et sa destination (mode debug). */
	private static final Stroke TARGET_LINE = new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0,
	        new float[] { 6, 6 }, 0);
	/** Opacité du petit fantôme posé sur la destination (mode debug). */
	private static final float TARGET_GHOST_OPACITY = 0.75f;
	/** Le texte « +1 VIE » monte de ce nombre de pixels par battement. */
	private static final int NEW_LIFE_TEXT_RISE = 1;
	/** Un message de points monte de ce nombre de pixels pendant son affichage, puis a disparu. */
	private static final int SCORE_MESSAGE_RISE = 24;
	/**
	 * La photo du dernier battement (4.6) : la vue ne voit jamais le modèle
	 * vivant. {@code null} avant le premier battement.
	 */
	private transient GameSnapshot snapshot;
	private final transient GhostView ghostView;
	private final transient KeyboardController keyboardController;
	private final transient LadybugDyingView ladybugDyingView;
	private final transient LadybugView ladybugView;
	private final transient ScreenBlockView screenBlockView;
	private final transient LadybugMessagesBundle ladybugMessagesBundle;
	/** Réglages de ce poste (aide, manette, debug), lus sans passer par le modèle (4.5). */
	private final transient LocalPreferences localPreferences;
	/** Couleurs du labyrinthe, réglables dans le XML (7E). */
	private final transient MazeTheme mazeTheme;
	/** Voile du mode lampe (7E-3). */
	private final transient LampVeil lampVeil;
	private final transient HiddenZoneMask hiddenZoneMask = new HiddenZoneMask();
	/** Prototype FPS : l'angle dessiné de la caméra, qui tourne en douceur vers le cap. */
	private final transient FpsCamera fpsCamera = new FpsCamera();

	public CentralView(GhostView ghostView,
					   KeyboardController keyboardController,
					   LadybugDyingView ladybugDyingView,
					   LadybugView ladybugView,
					   ScreenBlockView screenBlockView,
					   LadybugMessagesBundle ladybugMessagesBundle,
					   LocalPreferences localPreferences,
					   MazeTheme mazeTheme,
					   LampVeil lampVeil)  {
		this.lampVeil = lampVeil;
		this.localPreferences = localPreferences;
		this.mazeTheme = mazeTheme;
		this.ghostView = ghostView;
		this.keyboardController = keyboardController;
		this.ladybugDyingView = ladybugDyingView;
		this.ladybugView = ladybugView;
		this.screenBlockView = screenBlockView;
		this.ladybugMessagesBundle = ladybugMessagesBundle;
	}

	/**
	 * FIXME : même remarque que dans le modèle du jeu; appliquer un design pattern
	 * strategy; ça devient un peu dificile à lire
	 */
	private void draw(Graphics g) {
		var g2d = (Graphics2D) g;
		// prototype FPS : en pleine partie, la vue à la première personne remplace la vue du dessus
		if (localPreferences.isFpsView() && snapshot.is(GameStatus.IN_GAME)) {
			drawFirstPerson(g2d);
			return;
		}
		// la zone de jeu est faite pour le labyrinthe le plus large (7F) : un plus étroit y est centré
		g2d.translate(Math.max(0, (getWidth() - widthInPixels()) / 2), 0);
		drawMaze(g2d);

		if (snapshot.is(GameStatus.PROGRAM_STARTING)) {
			drawOneCenterTextLine(g2d, ladybugMessagesBundle.getMessage("welcome"));
			drawPresentationGhosts(g2d);
		} else if (snapshot.is(GameStatus.ASK_FORCE_END_GAME)) {
			drawLadybug(g2d, ladybugView);
			drawGhosts(g2d);
			drawTwoCenterTextLines(g2d, ladybugMessagesBundle.getMessage("exitGame")
					, ladybugMessagesBundle.getMessage("yesNo"));
		} else if (snapshot.is(GameStatus.PROGRAM_ASK_KEEP_PREVIOUS_GAME_LEVEL)) {
			drawGhosts(g2d);
			drawThreeCenterTextLines(g2d, ladybugMessagesBundle.getMessage("continue")
					, ladybugMessagesBundle.getMessage("previousGame")
					, ladybugMessagesBundle.getMessage("yesNo"));
		} else if (snapshot.is(GameStatus.GAME_STARTING)) {
			drawOneCenterTextLine(g2d, ladybugMessagesBundle.getMessage("getReady"));
		} else if (snapshot.is(GameStatus.LEVEL_STARTING)) {
			drawLadybug(g2d, ladybugView);
			drawGhosts(g2d);
			var text = ladybugMessagesBundle.getMessage("level")
					+ " "
					+ Utils.integerToRoman(snapshot.numLevel()).toLowerCase();
			drawOneCenterTextLine(g2d, text);
		} else if (snapshot.is(GameStatus.PROGRAM_LOBBY)) {
			drawGhosts(g2d);
			drawLobby(g2d);
		} else if (snapshot.is(GameStatus.PROGRAM_PRESENTATION)) {
			drawGhosts(g2d);
			if (localPreferences.isShowHelpForKeys()) {
				drawCenterTextLines(g2d, ladybugMessagesBundle.getMessage("help.keyboard.title")
						, ladybugMessagesBundle.getMessage("help.keyboard.sound")
						, ladybugMessagesBundle.getMessage("help.keyboard.ladybug.skin")
						, ladybugMessagesBundle.getMessage("help.keyboard.ghost.headband")
						, ladybugMessagesBundle.getMessage("help.keyboard.ghost.hat")
						, ladybugMessagesBundle.getMessage("help.keyboard.lamp")
						, ladybugMessagesBundle.getMessage("help.keyboard.camouflage")
						, ladybugMessagesBundle.getMessage("help.keyboard.ladybug.move")
						, ladybugMessagesBundle.getMessage("help.keyboard.ghost.move")
						, ladybugMessagesBundle.getMessage("help.keyboard.multi.player")
						, ladybugMessagesBundle.getMessage("help.keyboard.pause")
						, ladybugMessagesBundle.getMessage("help.keyboard.escape"));
			} else if (localPreferences.isShowHelpForXboxes()) {
				// convention Xbox (20.1) : A = oui, B = non ; Menu (≡) et Affichage (⧉) dessinés
				drawCenterTextLines(g2d, ladybugMessagesBundle.getMessage("help.xbox.title")
						, ladybugMessagesBundle.getMessage("help.xbox.yes")
						, ladybugMessagesBundle.getMessage("help.xbox.no")
						, ladybugMessagesBundle.getMessage("help.xbox.multi.player")
						, ladybugMessagesBundle.getMessage("help.xbox.pause")
						, ladybugMessagesBundle.getMessage("help.xbox.escape")
						, ladybugMessagesBundle.getMessage("help.xbox.sound")
						, ladybugMessagesBundle.getMessage("help.xbox.ladybug.skin")
						, ladybugMessagesBundle.getMessage("help.xbox.ghost.headband")
						, ladybugMessagesBundle.getMessage("help.xbox.ghost.hat")
						, ladybugMessagesBundle.getMessage("help.xbox.ladybug.move")
						, ladybugMessagesBundle.getMessage("help.xbox.ghost.move"));
			} else if (localPreferences.isAtLeastOneXboxOneConnected()) {
				drawTwoCenterTextLines(g2d, ladybugMessagesBundle.getMessage("sOrAToStart")
						, ladybugMessagesBundle.getMessage("f1OrViewForHelp"));
			} else {
				drawTwoCenterTextLines(g2d, ladybugMessagesBundle.getMessage("sToStart")
						, ladybugMessagesBundle.getMessage("f1ForHelp"));
			}
		} else if (snapshot.is(GameStatus.GAME_ENDING)
		        || snapshot.is(GameStatus.GAME_END)) {
			drawGhosts(g2d);
			var levelText = ladybugMessagesBundle.getMessage("endLevel")
					+ " "
			        + Utils.integerToRoman(snapshot.numLevel()).toLowerCase();
			drawTwoCenterTextLines(g2d, ladybugMessagesBundle.getMessage("gameOver"), levelText);
		} else if (snapshot.is(GameStatus.GAME_WON)
		        || snapshot.is(GameStatus.GAME_WINNING)) {
			// I24 : dernier niveau réussi, écran de victoire avec le score final
			drawTwoCenterTextLines(g2d, ladybugMessagesBundle.getMessage("victory"),
			        ladybugMessagesBundle.getMessage("finalScore") + " " + snapshot.score());
		} else if (snapshot.is(GameStatus.LEVEL_ENDING)) {
			drawTwoCenterTextLines(g2d, ladybugMessagesBundle.getMessage("nextLevel")
					, ladybugMessagesBundle.getMessage("getReady"));
		} else if (snapshot.ladybug().status() == LadybugStatus.DYING) {
			ladybugDyingView.inProgress(snapshot.ladybug().agonyDuration());
			drawGhosts(g2d);
			drawLadybug(g2d, ladybugDyingView);
		} else if (snapshot.ladybug().status() == LadybugStatus.DEAD) {
			ladybugDyingView.init();
		} else if (snapshot.ladybug().status() != LadybugStatus.DEAD) {
			drawLadybug(g2d, ladybugView);
			drawGhosts(g2d);
			drawScoresIncrement(g2d);
			drawNewLifeText(g2d);
		} else {
			var msg = "NO DISPLAY FOR STATUS " + snapshot.status();
			drawOneCenterTextLine(g2d, msg);
			logger.error(msg);
		}
		drawHiddenZones(g2d);
	}

	/**
	 * Prototype FPS : le labyrinthe vu des yeux de Ladybug. La caméra est au centre de sa case
	 * (la position du snapshot est le coin haut-gauche, en pixels) et regarde dans sa direction.
	 */
	private void drawFirstPerson(Graphics2D g2d) {
		var ladybug = snapshot.ladybug();
		localPreferences.followFpsHeading(ladybug.viewDirection());
		var heading = localPreferences.getFpsHeading();
		var cameraX = (double) ladybug.position().x() / GameMainConstants.BLOCK_SIZE + 0.5;
		var cameraY = (double) ladybug.position().y() / GameMainConstants.BLOCK_SIZE + 0.5;
		var visibility = VisibilityRule.of(snapshot, Perception.STANDARD);
		var sprites = FpsSprites.of(snapshot, visibility);
		// la caméra tourne en douceur vers le cap ; les commandes, elles, suivent le cap exact (un quart de tour)
		var angle = fpsCamera.follow(Math.atan2(heading.y(), heading.x()), System.nanoTime());
		FpsRenderer.render(g2d, snapshot.maze(), cameraX, cameraY, angle, getWidth(), getHeight(), sprites);
		drawMinimap(g2d, visibility);
	}

	/**
	 * Prototype FPS : le plan du labyrinthe, en petit dans le coin en haut à droite. C'est la vue
	 * du dessus ordinaire, réduite, avec Ladybug (disque bleu) et les fantômes (disques de leur
	 * couleur, blancs quand ils sont effrayés). Il montre tout le labyrinthe, sans brouillard ; les
	 * fantômes suivent la règle de visibilité (mode lampe, zones cachées).
	 */
	private void drawMinimap(Graphics2D g2d, VisibilityRule visibility) {
		var scale = Math.min(getWidth() * FPS_MINIMAP_WIDTH_RATIO, FPS_MINIMAP_MAX_WIDTH) / widthInPixels();
		var left = getWidth() - FPS_MINIMAP_MARGIN - widthInPixels() * scale;
		var map = (Graphics2D) g2d.create();
		map.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		map.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		// fond sombre, pour que le plan reste lisible sur n'importe quel mur
		map.setColor(new Color(0, 0, 0, 170));
		map.fill(new java.awt.geom.Rectangle2D.Double(left - 4, FPS_MINIMAP_MARGIN - 4,
		        widthInPixels() * scale + 8, heightInPixels() * scale + 8));
		map.translate(left, FPS_MINIMAP_MARGIN);
		map.scale(scale, scale);
		screenBlockView.displayWholeMaze(map, snapshot.maze(), snapshot.levelRendering());
		// la position d'un personnage est le coin haut-gauche de sa case, en pixels du labyrinthe
		var half = GameMainConstants.BLOCK_SIZE / 2.0;
		for (var ghost : FpsSprites.visibleGhosts(snapshot, visibility)) {
			var color = FpsSprites.isScared(ghost) ? Color.WHITE : GhostPalette.of(ghost.color());
			drawMinimapDisc(map, ghost.position().x() + half, ghost.position().y() + half, color);
		}
		// Ladybug en dernier : elle reste visible même quand un fantôme est sur la même case
		drawMinimapDisc(map, snapshot.ladybug().position().x() + half, snapshot.ladybug().position().y() + half,
		        FPS_MINIMAP_LADYBUG);
		map.dispose();
	}

	/** Un disque de la taille d'un personnage, centré en (x, y) dans le repère du labyrinthe. */
	private static void drawMinimapDisc(Graphics2D map, double x, double y, Color color) {
		map.setColor(color);
		map.fill(new java.awt.geom.Ellipse2D.Double(x - 16, y - 16, 32, 32));
	}


	/** En debug, les cases des zones cachées sont cerclées de rouge (chemins cachés). */
	private void drawHiddenZones(Graphics2D g2d) {
		if (localPreferences.isDebugMode()) {
			hiddenZoneMask.drawDebugOutlines(g2d, snapshot.maze());
		}
	}

	/**
	 * Lignes centrées, réparties sur 13 cases de haut quel que soit leur nombre
	 * (3.5.3c). Remplace {@code drawEightCenterTextLines}, qui plaçait à la main
	 * exactement 8 lignes : l'aide du clavier en compte maintenant 12 (P, F6, F7
	 * et Échap ajoutés).
	 */
	private void drawCenterTextLines(Graphics2D g2d, String... lines) {
		var x = widthInPixels();
		var y = heightInPixels();
		var metr = getFontMetrics(defaultFont);
		g2d.setColor(Color.white);
		g2d.setFont(defaultFont);
		var top = y / 2.0 - 6.5 * GameMainConstants.BLOCK_SIZE;
		var gap = lines.length > 1 ? 13.0 * GameMainConstants.BLOCK_SIZE / (lines.length - 1) : 0;
		for (var i = 0; i < lines.length; i++) {
			PadIcons.draw(g2d, lines[i], (x - PadIcons.width(lines[i], metr)) / 2, (int) (top + i * gap), metr);
		}
	}

	/** Le salon (20.3), dessiné à partir de sa seule photo. */
	private void drawLobby(Graphics2D g2d) {
		LobbyDrawing.draw(g2d, snapshot.lobby(), ladybugMessagesBundle::getMessage, this::characterImage,
		        widthInPixels(), heightInPixels(), getFontMetrics(defaultFont));
	}

	/** Le dessin d'un personnage du salon : Ladybug, ou le fantôme dans sa couleur. */
	private Image characterImage(String character) {
		if ("Ladybug".equals(character)) {
			return ladybugView.getImage(GameMainConstants.POINT_RIGHT);
		}
		return snapshot.ghosts().stream().filter(g -> g.name().equals(character)).findFirst()
		        .map(g -> GhostsBodyImages.of(g.color()).getImage()).orElse(null);
	}

	/** Largeur du labyrinthe en pixels (étape 4.4 : calculée par la vue). */
	private int widthInPixels() {
		return snapshot.maze().nbrBlocksByLine() * GameMainConstants.BLOCK_SIZE;
	}

	/** Hauteur du labyrinthe en pixels (étape 4.4 : calculée par la vue). */
	private int heightInPixels() {
		return snapshot.maze().nbrLines() * GameMainConstants.BLOCK_SIZE;
	}

	/**
	 * Dessine un fantôme éclairé comme le décor à sa position : en mode lampe il apparaît en fondu
	 * au bord du cercle de lumière, au lieu de surgir en pleine lumière dans le noir.
	 */
	private void drawLitGhost(Graphics2D g2d, GhostSnapshot ghost, VisibilityRule visibility) {
		var light = visibility.isEverythingVisible() || !ghost.computed() ? 1.0
		        : lampVeil.lightAt(visibility.observers(), visibility.lightRadiusInPixels(), ghost.position());
		var previous = g2d.getComposite();
		if (light < 1.0) {
			g2d.setComposite(AlphaComposite.SrcOver.derive((float) light));
		}
		g2d.drawImage(ghostView.getImage(ghost), ghost.position().x() + 1, ghost.position().y() + 1, this);
		g2d.setComposite(previous);
	}

	private void drawGhosts(Graphics2D g2d) {
		var ghosts = snapshot.ghosts();
		var visibility = VisibilityRule.of(snapshot, Perception.STANDARD);
		var hiddenCells = snapshot.maze().hiddenCells();
		ghosts.stream().filter(ghost -> visibility.isGhostVisible(ghost.position(), !ghost.computed()))
		        .filter(ghost -> !visibility.isInsideUnrevealedHiddenZone(ghost.position(), hiddenCells))
		        .forEach(g -> drawLitGhost(g2d, g, visibility));

		if (localPreferences.isDebugMode()) {
			g2d.setColor(Color.RED);
			ghosts.stream()
					.filter(ghost -> ghost.maximumAttackDist() > 0)
					.forEach(ghost -> g2d.drawOval(ghost.position().x() + 1 - ghost.maximumAttackDist() + GameMainConstants.BLOCK_SIZE / 2
							, ghost.position().y() + 1 - ghost.maximumAttackDist() + GameMainConstants.BLOCK_SIZE / 2
							, ghost.maximumAttackDist() * 2
							, ghost.maximumAttackDist() * 2));
			drawGhostTargets(g2d, ghosts);
		}
	}

	/**
	 * Mode debug : pour chaque fantôme qui vise une case, un trait pointillé de
	 * sa couleur jusqu'à cette case, et un petit fantôme de sa couleur posé dessus.
	 */
	void drawGhostTargets(Graphics2D g2d, List<GhostSnapshot> ghosts) {
		var previousStroke = g2d.getStroke();
		var previousComposite = g2d.getComposite();
		var half = GameMainConstants.BLOCK_SIZE / 2;
		var miniSize = GameMainConstants.BLOCK_SIZE / 2;
		for (var ghost : ghosts) {
			ghost.targetBlock().ifPresent(block -> {
				var target = Utils.convertBlockPointToGraphicPoint(block);
				var targetX = target.x() + half;
				var targetY = target.y() + half;
				g2d.setComposite(previousComposite);
				g2d.setColor(GhostPalette.of(ghost.color()));
				g2d.setStroke(TARGET_LINE);
				g2d.drawLine(ghost.position().x() + 1 + half, ghost.position().y() + 1 + half, targetX, targetY);
				g2d.setComposite(AlphaComposite.SrcOver.derive(TARGET_GHOST_OPACITY));
				g2d.drawImage(GhostsBodyImages.of(ghost.color()).getImage(), targetX - miniSize / 2,
				        targetY - miniSize / 2, miniSize, miniSize, this);
			});
		}
		g2d.setStroke(previousStroke);
		g2d.setComposite(previousComposite);
	}

	private void drawLadybug(Graphics2D g2d, LadybugCommun ladybugCommon) {
		var viewDirection = snapshot.ladybug().viewDirection();
		var getPosition = snapshot.ladybug().position();
		var image = ladybugCommon.getImage(viewDirection);
		g2d.drawImage(image, getPosition.x() + 1, getPosition.y() + 1, this);
	}

	private void drawMaze(Graphics2D g2d) {
		if (isWallHighlightOn() && screenBlockView.usesTubeWalls(snapshot.levelRendering())) {
			// effet doré, murs en tube : l'image des murs est dorée d'un seul bloc
			screenBlockView.displayWholeMazeGolden(g2d, snapshot.maze(), snapshot.levelRendering());
		} else if (isWallHighlightOn()) {
			// effet doré : murs dessinés case par case, teintés d'or
			for (var y = 0; y < heightInPixels(); y += GameMainConstants.BLOCK_SIZE) {
				for (var x = 0; x < widthInPixels(); x += GameMainConstants.BLOCK_SIZE) {
					screenBlockView.display(g2d, snapshot.maze(), snapshot.levelRendering(), x, y, true);
				}
			}
		} else {
			// image des murs gardée d'un battement à l'autre (7E-2)
			screenBlockView.displayWholeMaze(g2d, snapshot.maze(), snapshot.levelRendering());
		}
		// mode lampe : voile noir percé d'un cercle en dégradé autour de chaque observateur (7E-3)
		var visibility = VisibilityRule.of(snapshot, Perception.STANDARD);
		// zones cachées : dessinées comme des murs, révélées autour d'un personnage qui y est (chemins cachés)
		var hiddenCells = snapshot.maze().hiddenCells();
		screenBlockView.displayRevealed(g2d, snapshot.maze(), snapshot.levelRendering(),
		        visibility.revealedHiddenCells(hiddenCells), visibility.hiddenZoneObserverCentres(hiddenCells),
		        visibility.hiddenZoneVisionRadiusInPixels());
		if (!visibility.isEverythingVisible()) {
			lampVeil.draw(g2d, widthInPixels(), heightInPixels(), visibility.observers(),
			        visibility.lightRadiusInPixels());
		}
	}

	/** Une ligne de texte centrée, juste au-dessus du milieu de l'écran. */
	private void drawOneCenterTextLine(Graphics2D g2d, String text) {
		var metrics = useDefaultTextStyle(g2d);
		g2d.drawString(text, centeredX(metrics.stringWidth(text)), middleY() - GameMainConstants.BLOCK_SIZE);
	}

	/** Écran d'accueil : les fantômes alignés au milieu de l'écran, sous le message de bienvenue. */
	private void drawPresentationGhosts(Graphics2D g2d) {
		var ghosts = snapshot.ghosts();
		var firstX = widthInPixels() / 2 - (PRESENTATION_ROW_WIDTH_IN_BLOCKS * GameMainConstants.BLOCK_SIZE) / 2;
		var y = middleY();
		IntStream.range(0, ghosts.size())
		        .forEach(rank -> g2d.drawImage(ghostView.getImage(ghosts.get(rank)),
		                firstX + rank * PRESENTATION_GHOST_SPACING_IN_BLOCKS * GameMainConstants.BLOCK_SIZE, y, this));
	}

	private void drawScoresIncrement(Graphics2D g2d) {
		g2d.setColor(Color.WHITE);
		g2d.setFont(scoreFont);
		var metr = getFontMetrics(scoreFont);
		// Affichage des scores incréments : ils montent et s'effacent, comme « +1 VIE »
		var previous = g2d.getComposite();
		for (ScoreMessageSnapshot message : snapshot.scoreMessages()) {
			var x = message.position().x() + GameMainConstants.BLOCK_SIZE / 2 - metr.stringWidth(message.value()) / 2;
			var y = message.position().y() + GameMainConstants.BLOCK_SIZE / 2 - (int) (message.progress() * SCORE_MESSAGE_RISE);
			g2d.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, 1 - message.progress()))));
			g2d.drawString(message.value() + message.messageType().getEndMessage(), x, y);
		}
		g2d.setComposite(previous);
	}

	/** Trois lignes de texte centrées, à deux cases d'écart, autour du milieu de l'écran. */
	private void drawThreeCenterTextLines(Graphics2D g2d, String line1, String line2, String line3) {
		var metrics = useDefaultTextStyle(g2d);
		g2d.drawString(line1, centeredX(metrics.stringWidth(line1)), middleY() - 2 * GameMainConstants.BLOCK_SIZE);
		g2d.drawString(line2, centeredX(metrics.stringWidth(line2)), middleY());
		g2d.drawString(line3, centeredX(metrics.stringWidth(line3)), middleY() + 2 * GameMainConstants.BLOCK_SIZE);
	}

	/** Deux lignes centrées autour du milieu de l'écran, symboles de manette compris. */
	private void drawTwoCenterTextLines(Graphics2D g2d, String line1, String line2) {
		var metrics = useDefaultTextStyle(g2d);
		PadIcons.draw(g2d, line1, centeredX(PadIcons.width(line1, metrics)), middleY() - GameMainConstants.BLOCK_SIZE,
		        metrics);
		PadIcons.draw(g2d, line2, centeredX(PadIcons.width(line2, metrics)), middleY() + GameMainConstants.BLOCK_SIZE,
		        metrics);
	}

	/** Pose la couleur et la police des messages du centre de l'écran, et rend leurs mesures. */
	private FontMetrics useDefaultTextStyle(Graphics2D g2d) {
		g2d.setColor(Color.white);
		g2d.setFont(defaultFont);
		return getFontMetrics(defaultFont);
	}

	/** Abscisse qui centre un texte de cette largeur dans le labyrinthe. */
	private int centeredX(int textWidth) {
		return (widthInPixels() - textWidth) / 2;
	}

	/** Ordonnée du milieu du labyrinthe. */
	private int middleY() {
		return heightInPixels() / 2;
	}

	@PostConstruct
	public void init() {
		setFocusable(true);
		setBackground(Color.black);
		addKeyListener(keyboardController); // key listener pour les touches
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

	/**
	 * Une vie gagnée lance l'effet pour la durée du son ; sinon, un battement de
	 * moins (un battement = {@link GameMainConstants#PACE} ms).
	 */
	private void updateNewLifeEffect() {
		if (snapshot.ladybug().newLife()) {
			newLifeTotalBeats = Math.max(1, (durationLadybugNewLife + GameMainConstants.PACE - 1) / GameMainConstants.PACE);
			newLifeBeatsLeft = newLifeTotalBeats;
		} else if (newLifeBeatsLeft > 0) {
			newLifeBeatsLeft--;
		}
	}

	/** Vrai pendant toute la durée de l'effet « vie gagnée ». */
	boolean isNewLifeEffectOn() {
		return newLifeBeatsLeft > 0;
	}

	/** Battements écoulés depuis la vie gagnée. */
	private long newLifeElapsedBeats() {
		return newLifeTotalBeats - newLifeBeatsLeft;
	}

	/** Vrai pendant les phases allumées du clignotement : murs dorés. */
	boolean isWallHighlightOn() {
		return isNewLifeEffectOn() && (newLifeElapsedBeats() / BLINK_BEATS) % 2 == 0;
	}

	/**
	 * Texte doré « +1 VIE » au-dessus de Ladybug, qui monte et s'efface pendant
	 * l'effet, comme les messages de score (D25).
	 */
	private void drawNewLifeText(Graphics2D g2d) {
		if (!isNewLifeEffectOn()) {
			return;
		}
		var text = ladybugMessagesBundle.getMessage("newLife");
		var opacity = (float) newLifeBeatsLeft / newLifeTotalBeats;
		var position = snapshot.ladybug().position();
		var metrics = getFontMetrics(scoreFont);
		var x = position.x() + GameMainConstants.BLOCK_SIZE / 2 - metrics.stringWidth(text) / 2;
		var y = position.y() - (int) (newLifeElapsedBeats() * NEW_LIFE_TEXT_RISE);
		var previous = g2d.getComposite();
		g2d.setComposite(AlphaComposite.SrcOver.derive(opacity));
		g2d.setFont(scoreFont);
		g2d.setColor(mazeTheme.newLifeGold());
		g2d.drawString(text, x, y);
		g2d.setComposite(previous);
	}

	@Override
	public void onApplicationEvent(EventGameModel event) {
		snapshot = event.getSnapshot();
		updateNewLifeEffect();
		repaint();
	}


}
