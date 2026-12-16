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
package com.kycox.game.body;

import com.kycox.game.maze.Border;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.maze.Maze;
import java.util.EnumSet;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.input.InputSource;
import com.kycox.game.testutil.TextMazes;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Utils;
import com.kycox.game.tools.Position;

class LadybugsGroupTest {
	private static final Position GHOST = new Position(0, 0);

	private static Ladybug ladybugAt(int x, boolean alive) {
		var ladybug = mock(Ladybug.class);
		when(ladybug.getPosition()).thenReturn(new Position(x, 0));
		when(ladybug.isAllowedToDoActions()).thenReturn(alive);
		return ladybug;
	}

	@Test
	@DisplayName("le Ladybug le plus proche est visé, quel que soit son rang")
	void nearestLadybugIsTargeted() {
		var far = ladybugAt(100, true);
		var near = ladybugAt(10, true);
		var group = new LadybugsGroup(List.of(far, near));
		assertThat(group.nearestTo(GHOST)).isSameAs(near);
		assertThat(group.getLadybugs()).containsExactly(far, near);
	}

	@Test
	@DisplayName("les vies comptent pour les Ladybug des joueurs, et pour tous quand aucun n'en a")
	void livesCountForPlayedLadybugs() {
		var human = realLadybugAt(1, false);
		var computed = realLadybugAt(2, true);
		var group = new LadybugsGroup(List.of(human, computed));

		assertThat(group.countsLives(human)).isTrue();
		assertThat(group.countsLives(computed)).isFalse();

		human.setComputed(true);

		assertThat(group.countsLives(computed)).isTrue();
	}

	@Test
	@DisplayName("la partie est perdue quand les Ladybug des joueurs n'ont plus de vie, même si l'ordinateur joue encore")
	void theGameIsLostWithoutPlayedLadybugs() {
		var human = realLadybugAt(1, false);
		var computed = realLadybugAt(2, true);
		var group = new LadybugsGroup(List.of(human, computed));
		assertThat(group.isGameLost()).isFalse();

		human.setStatus(LadybugStatus.DEAD);
		human.setLeftLifes(0);

		assertThat(group.isGameLost()).isTrue();
	}

	@Test
	@DisplayName("un Ladybug mort n'est pas visé, même s'il est plus proche")
	void deadLadybugIsIgnored() {
		var alive = ladybugAt(100, true);
		var group = new LadybugsGroup(List.of(ladybugAt(10, false), alive));
		assertThat(group.nearestTo(GHOST)).isSameAs(alive);
	}

	@Test
	@DisplayName("un Ladybug qui clignote n'est pas visé tant qu'un autre peut l'être")
	void blinkingLadybugIsPassedOver() {
		var blinking = ladybugAt(10, true);
		when(blinking.isProtected()).thenReturn(true);
		var other = ladybugAt(100, true);
		var group = new LadybugsGroup(List.of(blinking, other));

		assertThat(group.nearestTo(GHOST)).isSameAs(other);
	}

	@Test
	@DisplayName("s'ils clignotent tous, le plus proche est visé quand même")
	void allBlinkingTheNearestIsTargeted() {
		var near = ladybugAt(10, true);
		var far = ladybugAt(100, true);
		when(near.isProtected()).thenReturn(true);
		when(far.isProtected()).thenReturn(true);
		var group = new LadybugsGroup(List.of(far, near));

		assertThat(group.nearestTo(GHOST)).isSameAs(near);
	}

	@Test
	@DisplayName("aucun en vie : le premier de la liste")
	void firstWhenNoneAlive() {
		var first = ladybugAt(100, false);
		var group = new LadybugsGroup(List.of(first, ladybugAt(10, false)));
		assertThat(group.nearestTo(GHOST)).isSameAs(first);
	}

	@Test
	@DisplayName("une partie sans Ladybug est refusée")
	void emptyGroupIsRejected() {
		List<Ladybug> none = List.of();
		assertThatThrownBy(() -> new LadybugsGroup(none)).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	@DisplayName("deux Ladybug sur la même case : la gomme n'est mangée qu'une fois")
	void aGumIsEatenOnlyOnce() {
		var block = new ScreenBlock(16, EnumSet.noneOf(Border.class));
		var maze = mock(Maze.class);
		when(maze.getScreenBlock(new Position(0, 0))).thenReturn(block);
		var first = new Ladybug();
		var second = new Ladybug();
		var group = new LadybugsGroup(List.of(first, second));

		group.setActions(maze);

		assertThat(first.isEatenAPoint()).isTrue();
		assertThat(second.isEatenAPoint()).isFalse();
		assertThat(second.hasEatenAFruit()).isFalse();
	}

	@Test
	@DisplayName("seuls les premiers Ladybug jouent, selon le nombre choisi")
	void onlyTheChosenNumberOfLadybugsPlays() {
		var first = new Ladybug();
		var second = new Ladybug();
		var third = new Ladybug();
		var group = new LadybugsGroup(List.of(first, second, third));
		assertThat(group.capacity()).isEqualTo(3);
		assertThat(group.getLadybugs()).containsExactly(first, second, third);

		group.setActiveCount(2);

		assertThat(group.getLadybugs()).containsExactly(first, second);
		assertThat(group.inPlay()).containsExactly(first, second);
	}

	@Test
	@DisplayName("un nombre de Ladybug impossible est refusé")
	void impossibleCountIsRejected() {
		var group = new LadybugsGroup(List.of(new Ladybug(), new Ladybug()));
		assertThatThrownBy(() -> group.setActiveCount(0)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> group.setActiveCount(3)).isInstanceOf(IllegalArgumentException.class);
		assertThat(group.getLadybugs()).hasSize(2);
	}

	@Test
	@DisplayName("choisir une couleur déjà prise l'échange, sans changer les noms")
	void chosenColorIsSwappedWithItsOwner() {
		var blue = new Ladybug();
		var red = new Ladybug();
		red.setColor(LadybugColor.RED);
		red.setName("Paprika");
		var group = new LadybugsGroup(List.of(blue, red));

		assertThat(group.chooseColor(0, LadybugColor.RED)).isTrue();

		assertThat(blue.getColor()).isEqualTo(LadybugColor.RED);
		assertThat(red.getColor()).isEqualTo(LadybugColor.BLUE);
		assertThat(blue.getName()).isEqualTo("Ladybug");
		assertThat(red.getName()).isEqualTo("Paprika");
	}

	@Test
	@DisplayName("une couleur libre est prise telle quelle, même si elle est la sienne")
	void freeColorIsSimplyTaken() {
		var blue = new Ladybug();
		var group = new LadybugsGroup(List.of(blue));

		assertThat(group.chooseColor(0, LadybugColor.BLUE)).isTrue();
		assertThat(group.chooseColor(0, LadybugColor.GREEN)).isTrue();

		assertThat(blue.getColor()).isEqualTo(LadybugColor.GREEN);
	}

	@Test
	@DisplayName("un rang qui ne joue pas n'a pas de couleur à choisir")
	void colorOfAnInactiveSeatIsRefused() {
		var group = new LadybugsGroup(List.of(new Ladybug(), new Ladybug()));
		group.setActiveCount(1);

		assertThat(group.chooseColor(1, LadybugColor.RED)).isFalse();
		assertThat(group.chooseColor(-1, LadybugColor.RED)).isFalse();
	}

	@Test
	@DisplayName("les noms de tous les Ladybug sont connus, en jeu ou non")
	void namesCoverEveryLadybug() {
		var first = new Ladybug();
		var second = new Ladybug();
		second.setName("Paprika");
		var group = new LadybugsGroup(List.of(first, second));
		group.setActiveCount(1);

		assertThat(group.names()).containsExactly("Ladybug", "Paprika");
	}

	private static Ladybug realLadybugAt(int x, boolean computed) {
		var ladybug = new Ladybug();
		ladybug.setPosition(Utils.convertBlockPointToGraphicPoint(new Position(x, 0)));
		ladybug.setComputed(computed);
		return ladybug;
	}

	@Test
	@DisplayName("pilotComputed : l'ordinateur dirige ses Ladybug, pas ceux des joueurs ni ceux qui agonisent")
	void pilotComputedDrivesOnlyComputedLadybugs() {
		var maze = TextMazes.of("o....");
		var computed = realLadybugAt(2, true);
		var human = realLadybugAt(3, false);
		var dying = realLadybugAt(4, true);
		dying.setStatus(LadybugStatus.DYING);
		var ghosts = new GhostsGroup();
		ghosts.setGhosts(List.of());

		new LadybugsGroup(List.of(computed, human, dying)).pilotComputed(ghosts, maze);

		assertThat(computed.getPlayerInput().requested()).isEqualTo(GameMainConstants.POINT_LEFT);
		assertThat(computed.getPlayerInput().lastSource()).contains(InputSource.COMPUTER);
		assertThat(human.getPlayerInput().hasRequest()).isFalse();
		assertThat(dying.getPlayerInput().hasRequest()).isFalse();
	}

	@Test
	@DisplayName("pilotComputed : sans rien à faire, la demande précédente reste")
	void pilotComputedKeepsTheLastRequestWhenThereIsNothingToDo() {
		var computed = realLadybugAt(1, true);
		computed.getPlayerInput().request(GameMainConstants.POINT_RIGHT);
		var ghosts = new GhostsGroup();
		ghosts.setGhosts(List.of());

		new LadybugsGroup(List.of(computed)).pilotComputed(ghosts, TextMazes.of("...."));

		assertThat(computed.getPlayerInput().requested()).isEqualTo(GameMainConstants.POINT_RIGHT);
	}
}
