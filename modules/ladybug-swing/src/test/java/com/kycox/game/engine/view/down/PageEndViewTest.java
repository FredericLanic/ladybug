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

import com.kycox.game.snapshot.Viewpoint;
import com.kycox.game.snapshot.LivesSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.engine.view.ghost.GhostsBodyImages;
import com.kycox.game.body.ghost.GhostColor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.GameMessaging;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.images.Screen;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.testutil.Snapshots;

/**
 * Le bandeau du bas : il recopie la photo de chaque battement (score, vies, joueurs)
 * dans {@link StatusGameView}, et n'y change le message qu'une fois par 800 ms.
 */
class PageEndViewTest {
	private GameMessaging gameMessaging;
	private GhostView ghostView;
	private LadybugView ladybugView;
	private Screen screen;

	@BeforeEach
	void setUp() {
		gameMessaging = mock(GameMessaging.class);
		ghostView = mock(GhostView.class);
		ladybugView = mock(LadybugView.class);
		screen = mock(Screen.class);
	}

	private static EventGameModel eventWithOneHumanGhost() {
		var snapshot = Snapshots.inGame(Snapshots.ladybug(false, false), List.of(Snapshots.humanGhost(false, false)));
		return new EventGameModel(new Object(), snapshot);
	}

	@Test
	@DisplayName("chaque battement recopie la photo dans le bandeau de score")
	void eachBeatCopiesTheSnapshotIntoTheStatusView() {
		var statusGameView = mock(StatusGameView.class);
		var ghostImage = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
		var ladybugImage = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
		when(ghostView.getImage(any())).thenReturn(ghostImage);
		when(ladybugView.getStaticView(any())).thenReturn(ladybugImage);
		when(gameMessaging.get()).thenReturn("READY");
		var view = new PageEndView(gameMessaging, ghostView, ladybugView, screen, statusGameView);

		view.onApplicationEvent(eventWithOneHumanGhost());

		verify(statusGameView).setPlayers(List.of(new StatusGameView.PlayerLives(ladybugImage, 3),
		        new StatusGameView.PlayerLives(ghostImage, 3)));
		verify(statusGameView).setInGame(true);
		verify(statusGameView).setScore(0);
		verify(statusGameView).setCurrentProgramMessage("READY");
	}

	@Test
	@DisplayName("en réseau, les vies d'un fantôme caché par la lampe restent au bandeau")
	void theLivesOfAHiddenGhostStay() {
		var statusGameView = mock(StatusGameView.class);
		var seen = Snapshots.inGame(Snapshots.ladybug(false, false), List.of());
		var lives = List.<LivesSnapshot>of(new LivesSnapshot.OfGhost("Krok", GhostColor.RED, 2));
		var snapshot = new GameSnapshot(seen.status(), 1, 0, 2, seen.ladybugs(), seen.ghosts(), seen.maze(), true,
		        seen.levelRendering(), List.of(), List.of(), lives, Viewpoint.LOCAL);
		var view = new PageEndView(gameMessaging, ghostView, ladybugView, screen, statusGameView);

		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));

		verify(statusGameView).setPlayers(
		        List.of(new StatusGameView.PlayerLives(GhostsBodyImages.of(GhostColor.RED).getImage(), 2)));
		verify(ghostView, never()).getImage(any());
	}

	@ParameterizedTest
	@EnumSource(value = GameStatus.class, names = { "PROGRAM_STARTING", "PROGRAM_PRESENTATION",
	        "PROGRAM_PRESENTATION_START", "PROGRAM_LOBBY" })
	@DisplayName("au menu et dans la salle, aucune vie n'est encore définie : le bandeau n'en montre pas")
	void noLivesAreShownBeforeTheGame(GameStatus menuStatus) {
		var statusGameView = mock(StatusGameView.class);
		var view = new PageEndView(gameMessaging, ghostView, ladybugView, screen, statusGameView);

		view.onApplicationEvent(new EventGameModel(new Object(), eventWithOneHumanGhost().getSnapshot().withStatus(menuStatus)));

		verify(statusGameView).setPlayers(List.of());
	}

	@ParameterizedTest
	@EnumSource(value = GameStatus.class, names = { "LEVEL_STARTING", "LEVEL_ENDING", "GAME_ENDING", "GAME_WON" })
	@DisplayName("entre deux niveaux et en fin de partie, les vies restent au bandeau")
	void theLivesStayDuringAndAfterTheGame(GameStatus gameStatus) {
		var statusGameView = mock(StatusGameView.class);
		var image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
		when(ghostView.getImage(any())).thenReturn(image);
		when(ladybugView.getStaticView(any())).thenReturn(image);
		var view = new PageEndView(gameMessaging, ghostView, ladybugView, screen, statusGameView);

		view.onApplicationEvent(new EventGameModel(new Object(), eventWithOneHumanGhost().getSnapshot().withStatus(gameStatus)));

		verify(statusGameView).setPlayers(List.of(new StatusGameView.PlayerLives(image, 3), new StatusGameView.PlayerLives(image, 3)));
	}

	@Test
	@DisplayName("un deuxième battement immédiat ne change pas le message affiché")
	void theMessageStaysWhileItsTimerRuns() {
		var statusGameView = mock(StatusGameView.class);
		when(gameMessaging.get()).thenReturn("READY", "GO");
		var view = new PageEndView(gameMessaging, ghostView, ladybugView, screen, statusGameView);

		view.onApplicationEvent(eventWithOneHumanGhost());
		view.onApplicationEvent(eventWithOneHumanGhost());

		verify(statusGameView).setCurrentProgramMessage("READY");
		verify(statusGameView, never()).setCurrentProgramMessage("GO");
		verify(gameMessaging).get();
	}

	@Test
	@DisplayName("la taille donnée au bandeau règle celle du score : largeur du jeu, demi-hauteur")
	void preferredSizeSizesTheScoreView() {
		var statusGameView = new StatusGameView();
		when(screen.getGameZoneWidth()).thenReturn(400.0);
		var view = new PageEndView(gameMessaging, ghostView, ladybugView, screen, statusGameView);

		view.setPreferredSize(new Dimension(600, 100));

		assertThat(view.getPreferredSize()).isEqualTo(new Dimension(600, 100));
		assertThat(statusGameView.getPreferredSize()).isEqualTo(new Dimension(400, 50));
		assertThat(view.getComponentCount()).isEqualTo(2);
	}

	@Test
	@DisplayName("le bandeau ne prend jamais le focus et se peint sans photo")
	void notFocusableAndPaintsWithoutSnapshot() {
		var view = new PageEndView(gameMessaging, ghostView, ladybugView, screen, new StatusGameView());
		view.init();
		view.setSize(10, 10);
		var image = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();

		view.paintComponent(graphics);
		graphics.dispose();

		assertThat(view.isFocusable()).isFalse();
		verify(gameMessaging, never()).get();
		verify(ghostView, never()).getImage(any());
	}
}
