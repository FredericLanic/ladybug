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
package com.kycox.game.engine.view.screen;

import com.kycox.game.snapshot.Viewpoint;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.ladybug.LadybugDyingView;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.engine.view.map.LampVeil;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.tools.Position;

/** Le dessin de plusieurs Ladybug : couleur, ordre, morts et clignotement de protection. */
class LadybugsDrawingTest {
	private final ProtectionBlink blink = new ProtectionBlink();
	private final BodiesDrawing bodies = new BodiesDrawing(mock(GhostView.class), mock(LampVeil.class),
	        new LocalPreferences(), blink);
	private final Graphics2D g2d = mock(Graphics2D.class);
	private final LadybugView view = mock(LadybugView.class);
	private final LadybugDyingView dyingView = mock(LadybugDyingView.class);
	private final BufferedImage blue = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
	private final BufferedImage red = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);

	private static LadybugSnapshot ladybug(LadybugColor color, int x, LadybugStatus status, boolean isProtected,
	        boolean countsLives) {
		var position = new Position(x, 0);
		return new LadybugSnapshot(color.name(), color, position, position, position, status, 3, false, 0, false,
		        false, 0, isProtected, countsLives);
	}

	private void draw(LadybugSnapshot... ladybugs) {
		var snapshot = mock(GameSnapshot.class);
		when(snapshot.ladybugs()).thenReturn(List.of(ladybugs));
		when(view.getImage(any(), eq(LadybugColor.BLUE))).thenReturn(blue);
		when(view.getImage(any(), eq(LadybugColor.RED))).thenReturn(red);
		bodies.drawLadybugs(g2d, new ScreenFrame(snapshot, null), view);
	}

	@Test
	@DisplayName("chaque Ladybug dans sa couleur, celui du joueur par-dessus, le mort absent")
	void thePlayersAreDrawnLast() {
		draw(ladybug(LadybugColor.BLUE, 0, LadybugStatus.NORMAL, false, true),
		        ladybug(LadybugColor.RED, 48, LadybugStatus.NORMAL, false, false),
		        ladybug(LadybugColor.GREEN, 96, LadybugStatus.DEAD, false, false));

		var order = inOrder(g2d);
		order.verify(g2d).drawImage(red, 49, 1, null);
		order.verify(g2d).drawImage(blue, 1, 1, null);
		verify(g2d, never()).drawImage(any(), eq(97), anyInt(), isNull());
	}

	@Test
	@DisplayName("quand tous sont morts, l'écran arrêté les montre quand même")
	void allDeadAreStillShown() {
		draw(ladybug(LadybugColor.BLUE, 0, LadybugStatus.DEAD, false, true));

		verify(g2d).drawImage(blue, 1, 1, null);
	}

	@Test
	@DisplayName("un Ladybug protégé pâlit un temps sur deux")
	void aProtectedLadybugBlinks() {
		var protectedOne = ladybug(LadybugColor.BLUE, 0, LadybugStatus.NORMAL, true, true);
		draw(protectedOne);
		verify(g2d, never()).setComposite(any());

		for (var beat = 0; beat < ProtectionBlink.BEATS_PER_STATE; beat++) {
			blink.beat();
		}
		draw(protectedOne);

		verify(g2d).setComposite(AlphaComposite.SrcOver.derive(0.3f));
		assertThat(blink.isFaded()).isTrue();
	}

	@Test
	@DisplayName("en jeu, Cox mort n'empêche pas de voir les autres ni les fantômes")
	void theGameGoesOnAroundTheDeadAndTheDying() {
		var alive = ladybug(LadybugColor.RED, 48, LadybugStatus.NORMAL, false, true);
		var dying = ladybug(LadybugColor.GREEN, 96, LadybugStatus.DYING, false, true);
		var game = inGame(ladybug(LadybugColor.BLUE, 0, LadybugStatus.DEAD, false, true), alive, dying);
		when(dyingView.nextImage(dying)).thenReturn(blue);

		game.screen().draw(g2d, game.frame());

		verify(g2d).drawImage(red, 49, 1, null);
		verify(g2d).drawImage(blue, 97, 1, null);
		verify(g2d, never()).drawImage(any(), eq(1), anyInt(), isNull());
		verify(dyingView).forget("BLUE");
		verify(dyingView).forget("RED");
		verify(dyingView, never()).forget("GREEN");
		verify(game.ghosts(), atLeastOnce()).ghosts();
		verify(game.popups()).draw(g2d, game.frame());
	}

	@Test
	@DisplayName("en jeu, quand tous sont morts, rien n'est dessiné")
	void nothingIsDrawnWhenEveryoneIsDead() {
		var game = inGame(ladybug(LadybugColor.BLUE, 0, LadybugStatus.DEAD, false, true));

		game.screen().draw(g2d, game.frame());

		verifyNoInteractions(g2d);
		verify(game.popups(), never()).draw(any(), any());
	}

	@Test
	@DisplayName("en réseau, la lampe peut cacher tous les Ladybug : la partie reste dessinée")
	void theGameGoesOnWhenTheLampHidesEveryLadybug() {
		var game = inGame();
		doReturn(new Viewpoint.Remote(null, List.of(new Position(0, 0)))).when(game.ghosts()).viewpoint();

		game.screen().draw(g2d, game.frame());

		verify(game.ghosts(), atLeastOnce()).ghosts();
		verify(game.popups()).draw(g2d, game.frame());
	}

	@Test
	@DisplayName("en réseau sans lampe, quand tous sont morts, rien n'est dessiné")
	void nothingIsDrawnOnlineWithoutLampWhenEveryoneIsDead() {
		var game = inGame(ladybug(LadybugColor.BLUE, 0, LadybugStatus.DEAD, false, true));
		doReturn(new Viewpoint.Remote(null, List.of())).when(game.ghosts()).viewpoint();

		game.screen().draw(g2d, game.frame());

		verifyNoInteractions(g2d);
	}

	private record Game(InGameScreen screen, ScreenFrame frame, GameSnapshot ghosts, GamePopups popups) {
	}

	private Game inGame(LadybugSnapshot... ladybugs) {
		var snapshot = mock(GameSnapshot.class, RETURNS_DEEP_STUBS);
		when(snapshot.ladybugs()).thenReturn(List.of(ladybugs));
		// doReturn : un « deep stub » ne sait pas simuler une interface scellée
		doReturn(Viewpoint.LOCAL).when(snapshot).viewpoint();
		when(snapshot.ghosts()).thenReturn(List.of());
		when(view.getImage(any(), eq(LadybugColor.RED))).thenReturn(red);
		var popups = mock(GamePopups.class);
		var characters = new CharacterViews(mock(GhostView.class), view, dyingView);
		return new Game(new InGameScreen(characters, bodies, popups), new ScreenFrame(snapshot, null), snapshot,
		        popups);
	}
}
