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
package com.kycox.game.engine.view.down;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Image;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import javax.swing.BoxLayout;
import javax.swing.JPanel;

import org.springframework.context.ApplicationListener;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.ghost.GhostsBodyImages;
import com.kycox.game.engine.view.images.MainGraphicStructure;
import com.kycox.game.engine.view.images.Screen;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.LivesSnapshot;
import com.kycox.game.tools.timer.SimpleTimer;

import jakarta.annotation.PostConstruct;

@GuiComponent
public class PageEndView extends JPanel implements ApplicationListener<EventGameModel>, MainGraphicStructure {
	private static final long DURATION_MESSAGE_SHOWING = 800;
	/** Les statuts du menu et de la salle, avant toute partie. */
	private static final Set<GameStatus> BEFORE_THE_GAME = EnumSet.of(GameStatus.PROGRAM_STARTING,
	        GameStatus.PROGRAM_PRESENTATION_START, GameStatus.PROGRAM_PRESENTATION, GameStatus.PROGRAM_LOBBY);
	private final transient GameMessaging gameMessaging;
	private final transient GhostView ghostView;
	private final transient LadybugView ladybugView;
	private final transient Screen screen;
	private final StatusGameView statusGameView;
	/** La photo du dernier battement (4.6). */
	private transient GameSnapshot snapshot;
	private final JPanel jPanelLadybugKinematique = new JPanel();
	private final JPanel jPanelMainScore = new JPanel();
	private final transient SimpleTimer simpleTimer = new SimpleTimer();

	public PageEndView(GameMessaging gameMessaging, GhostView ghostView, LadybugView ladybugView, Screen screen, StatusGameView statusGameView) {
		this.gameMessaging = gameMessaging;
		this.ghostView = ghostView;
		this.ladybugView = ladybugView;
		this.screen = screen;
		this.statusGameView = statusGameView;
	}

	@PostConstruct
	public void init() {
		setFocusable(false);
	}

	private void initJPanelInside(Dimension parentDimension) {
		var dimension = new Dimension();
		dimension.setSize(parentDimension.getWidth(), parentDimension.getHeight() / 2);
		//
		addPanel(jPanelMainScore, dimension, BorderLayout.PAGE_START);
		addPanel(jPanelLadybugKinematique, dimension, BorderLayout.PAGE_END);
		//
		var preferredSize = new Dimension();
		preferredSize.setSize(screen.getGameZoneWidth(), dimension.getHeight());
		statusGameView.setPreferredSize(preferredSize);
		jPanelMainScore.add(statusGameView, BorderLayout.CENTER);
		//
		jPanelMainScore.setBackground(Color.BLACK);
		jPanelLadybugKinematique.setBackground(Color.BLACK);
	}

	@Override
	public void paintComponent(Graphics g) {
		// fond noir toujours peint, même avant le premier battement (4.1)
		super.paintComponent(g);
	}

	@Override
	public void setPreferredSize(Dimension preferredSize) {
		super.setPreferredSize(preferredSize);
		initJPanelInside(preferredSize);
	}

	private void setVariableToScoreView() {
		statusGameView.setPlayers(players());
		statusGameView.setInGame(snapshot.isInGame());
		statusGameView.setScore(snapshot.score());
		if (!simpleTimer.isRunning()) {
			var newMessage = gameMessaging.get();
			statusGameView.setCurrentProgramMessage(newMessage);
			simpleTimer.launch(DURATION_MESSAGE_SHOWING);
		}
	}

	/**
	 * Les personnages dont les vies comptent : les Ladybug, puis les fantômes. Au menu et dans la salle, les vies ne
	 * sont pas encore définies : le bandeau n'en montre aucune.
	 */
	private List<StatusGameView.PlayerLives> players() {
		if (BEFORE_THE_GAME.contains(snapshot.status())) {
			return List.of();
		}
		return snapshot.lives().stream().map(this::playerLives).toList();
	}

	private StatusGameView.PlayerLives playerLives(LivesSnapshot lives) {
		var image = switch (lives) {
		case LivesSnapshot.OfLadybug ladybug -> ladybugView.getStaticView(ladybug.color());
		case LivesSnapshot.OfGhost ghost -> imageOf(ghost);
		};
		return new StatusGameView.PlayerLives(image, lives.leftLifes());
	}

	/** Le fantôme tel qu'il est à l'écran ; caché par la lampe, son corps au repos. */
	private Image imageOf(LivesSnapshot.OfGhost lives) {
		return snapshot.ghosts().stream().filter(ghost -> ghost.name().equals(lives.name())).findFirst()
		        .map(ghostView::getImage).orElseGet(() -> GhostsBodyImages.of(lives.color()).getImage());
	}

	@Override
	public void onApplicationEvent(EventGameModel event) {
		snapshot = event.getSnapshot();
		setVariableToScoreView();
		repaint();
	}
}

