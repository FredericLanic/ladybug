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
package com.kycox.game.engine.score;

import com.kycox.game.snapshot.MessageType;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.constant.fruits.Fruits;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.body.action.ghost.GhostActions;
import com.kycox.game.tools.Position;

/**
 * Tests de {@link Score}.
 * <p>
 * Organisation de chaque test en trois temps (voir
 * {@code doc/patterns/test-unitaire.md}) :
 * <ol>
 * <li><b>Arrange</b> : on prépare la situation (ici avec des « mocks » Mockito
 * de {@link Ladybug} et de {@link GhostsGroup}) ;</li>
 * <li><b>Act</b> : on appelle la méthode testée ;</li>
 * <li><b>Assert</b> : on vérifie le résultat.</li>
 * </ol>
 */
class ScoreTest {
	private GhostsGroup ghostsGroup;
	private GroupMessages groupMessages;
	private Ladybug ladybug;
	private Score score;

	@BeforeEach
	void setUp() {
		// Fruits est une vraie instance : sa table de scores fait partie du test
		score = new Score(new Fruits());
		score.init();
		// Mocks : par défaut, toutes leurs méthodes « boolean » renvoient false
		// et getNbrEatenGhosts() renvoie 0
		ladybug = mock(Ladybug.class);
		ghostsGroup = mock(GhostsGroup.class);
		groupMessages = mock(GroupMessages.class);
	}

	@Test
	@DisplayName("Rien ne se passe : le score reste à zéro")
	void nothingHappens() {
		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages);

		assertThat(score.getScore()).isZero();
	}

	@Test
	@DisplayName("Une gomme rapporte 1 point")
	void simplePoint() {
		// Arrange
		when(ladybug.isEatenAPoint()).thenReturn(true);
		// Act
		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages);
		// Assert
		assertThat(score.getScore()).isEqualTo(GameMainConstants.SCORE_SIMPLE_POINT);
	}

	@Test
	@DisplayName("Une méga-gomme rapporte 10 points")
	void megaPoint() {
		when(ladybug.isEatenAMegaPoint()).thenReturn(true);

		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages);

		assertThat(score.getScore()).isEqualTo(GameMainConstants.SCORE_MEGA_POINT);
	}

	@Test
	@DisplayName("Une téléportation rapporte 15 points")
	void teleport() {
		when(ladybug.isToBeTeleported()).thenReturn(true);

		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages);

		assertThat(score.getScore()).isEqualTo(GameMainConstants.SCORE_TELEPORT_POINT);
	}

	@Test
	@DisplayName("Une cerise (fruit n° 1) rapporte 5 points")
	void fruit() {
		when(ladybug.hasEatenAFruit()).thenReturn(true);
		when(ladybug.getEatenAIdRefFruit()).thenReturn(1);

		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages);

		assertThat(score.getScore()).isEqualTo(5);
	}

	@Test
	@DisplayName("Un fantôme mangé rapporte 15 points, comme l'affiche le message")
	void eatenGhost() {
		when(ghostsGroup.getNbrEatenGhosts()).thenReturn(1);

		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages);

		assertThat(score.getScore()).isEqualTo(GameMainConstants.SCORE_EATEN_GHOST);
	}

	@Test
	@DisplayName("Le compteur de vie supplémentaire suit le score et repart à zéro sur demande")
	void incrementScoreForNewLife() {
		score.addScore(150);
		score.addScore(60);
		assertThat(score.getIncrementScore()).isEqualTo(210)
		        .isGreaterThanOrEqualTo(score.getNbrPointsForNewLife());

		score.initIncrementScore();

		assertThat(score.getIncrementScore()).isZero();
		assertThat(score.getScore()).isEqualTo(210);
	}

	@Test
	@DisplayName("init() remet le score et le compteur de vie supplémentaire à zéro")
	void initResetsScoreAndIncrement() {
		score.addScore(100);

		score.init();

		assertThat(score.getScore()).isZero();
		assertThat(score.getIncrementScore()).isZero();
	}

	@Test
	@DisplayName("Rien de spécial : aucun message n'est affiché")
	void noMessageWhenNothingHappens() {
		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages);

		verifyNoInteractions(groupMessages);
	}

	@Test
	@DisplayName("Une méga-gomme affiche ses points à la position de Ladybug")
	void megaPointMessage() {
		var position = new Position(40, 50);
		when(ladybug.isEatenAMegaPoint()).thenReturn(true);
		when(ladybug.getPosition()).thenReturn(position);

		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages);

		verify(groupMessages).add(position, Integer.toString(GameMainConstants.SCORE_MEGA_POINT), MessageType.POINT);
	}

	@Test
	@DisplayName("Une téléportation affiche ses points à la position de Ladybug")
	void teleportMessage() {
		var position = new Position(60, 70);
		when(ladybug.isToBeTeleported()).thenReturn(true);
		when(ladybug.getPosition()).thenReturn(position);

		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages);

		verify(groupMessages).add(position, Integer.toString(GameMainConstants.SCORE_TELEPORT_POINT),
		        MessageType.POINT);
	}

	@Test
	@DisplayName("Un fruit affiche son score à la position de Ladybug")
	void fruitMessage() {
		var position = new Position(80, 90);
		when(ladybug.hasEatenAFruit()).thenReturn(true);
		when(ladybug.getEatenAIdRefFruit()).thenReturn(1);
		when(ladybug.getPosition()).thenReturn(position);

		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages);

		verify(groupMessages).add(position, "5", MessageType.POINT);
	}

	@Test
	@DisplayName("Seul le fantôme mangé affiche ses points, à sa propre position")
	void eatenGhostMessage() {
		var eatenPosition = new Position(100, 110);
		var eaten = ghostWith(true, eatenPosition);
		var safe = ghostWith(false, new Position(120, 130));
		when(ghostsGroup.getGhosts()).thenReturn(List.of(safe, eaten));

		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages);

		verify(groupMessages).add(eatenPosition, Integer.toString(GameMainConstants.SCORE_EATEN_GHOST),
		        MessageType.POINT);
		verifyNoMoreInteractions(groupMessages);
	}

	@Test
	@DisplayName("Une gomme cachée rapporte 5 points, avec son message")
	void hiddenPointIsABonus() {
		var cell = new Position(5, 3);
		var where = new Position(240, 144);
		when(ladybug.isEatenAPoint()).thenReturn(true);
		when(ladybug.getPositionBlock()).thenReturn(cell);
		when(ladybug.getPosition()).thenReturn(where);

		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages, cell::equals);

		assertThat(score.getScore()).isEqualTo(GameMainConstants.SCORE_HIDDEN_POINT).isEqualTo(5);
		verify(groupMessages).add(where, "5", MessageType.POINT);
		verifyNoMoreInteractions(groupMessages);
	}

	@Test
	@DisplayName("Une gomme hors zone cachée reste à 1 point, sans message")
	void normalPointOutsideHiddenZone() {
		when(ladybug.isEatenAPoint()).thenReturn(true);
		when(ladybug.getPositionBlock()).thenReturn(new Position(1, 1));

		score.setScoreAndMessages(ghostsGroup, List.of(ladybug), groupMessages, new Position(5, 3)::equals);

		assertThat(score.getScore()).isEqualTo(GameMainConstants.SCORE_SIMPLE_POINT);
		verifyNoInteractions(groupMessages);
	}

	/** Un faux fantôme, mangé ou non, à une position donnée. */
	private static Ghost ghostWith(boolean eatenByLadybug, Position position) {
		var actions = mock(GhostActions.class);
		when(actions.isEatenByLadybug()).thenReturn(eatenByLadybug);
		var ghost = mock(Ghost.class);
		when(ghost.getGhostActions()).thenReturn(actions);
		when(ghost.getPosition()).thenReturn(position);
		return ghost;
	}

	@Test
	@DisplayName("à deux Ladybug, chacun rapporte sa gomme et le fantôme mangé compte une seule fois")
	void eachLadybugScoresAndGhostsCountOnce() {
		var first = mock(Ladybug.class);
		var second = mock(Ladybug.class);
		when(first.isEatenAPoint()).thenReturn(true);
		when(second.isEatenAPoint()).thenReturn(true);
		var ghosts = mock(GhostsGroup.class);
		when(ghosts.getNbrEatenGhosts()).thenReturn(1);
		var fresh = new Score(mock(Fruits.class));

		fresh.setScoreAndMessages(ghosts, List.of(first, second), mock(GroupMessages.class));

		assertThat(fresh.getScore())
		        .isEqualTo(2 * GameMainConstants.SCORE_SIMPLE_POINT + GameMainConstants.SCORE_EATEN_GHOST);
	}
}
