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
package com.kycox.game.engine.view.fps;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ghost.Ghost.MoveStyle;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.visibility.VisibilityRule;
import com.kycox.game.engine.view.fps.FpsRenderer.Sprite;
import com.kycox.game.engine.view.ghost.GhostPalette;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.Viewpoint;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.testutil.Mazes;
import com.kycox.game.testutil.Snapshots;
import com.kycox.game.tools.Perception;
import com.kycox.game.tools.Position;

/**
 * Les objets du rendu à la première personne : quelles gommes et quels fantômes de la photo de la
 * partie deviennent des {@link Sprite}, selon la règle de visibilité de la vue du dessus.
 */
class FpsSpritesTest {
	private static final Position ORIGIN = new Position(0, 0);
	private static final Position FAR = new Position(480, 480);
	private static final VisibilityRule EVERYTHING_VISIBLE = new VisibilityRule(true, List.of(), Perception.STANDARD);
	/** Tout est visible, mais personne n'est près de la zone cachée (2, 2) : elle reste fermée. */
	private static final VisibilityRule NOBODY_NEAR_THE_HIDDEN_ZONE = new VisibilityRule(true, List.of(ORIGIN),
	        Perception.STANDARD);
	/** Mode lampe : seul ce qui est près de la case (0, 0) est vu. */
	private static final VisibilityRule LAMP_AT_ORIGIN = new VisibilityRule(false, List.of(ORIGIN), Perception.STANDARD);

	private static CellSnapshot withPoint(CellSnapshot c, boolean megaPoint) {
		return new CellSnapshot(c.coordinate(), c.borderLeft(), c.borderUp(), c.borderRight(), c.borderDown(), false,
		        !megaPoint, megaPoint, false, false, 0);
	}

	private static GhostSnapshot ghost(GhostColor color, Position position, GhostStatus status, boolean computed,
	        boolean dying) {
		return new GhostSnapshot("Ghost", color, position, ORIGIN, ORIGIN, status, computed, 3, false, dying, false, 0,
		        MoveStyle.MOVE_DEFAULT, 0, null);
	}

	private static GameSnapshot snapshot(MazeSnapshot maze, List<GhostSnapshot> ghosts) {
		var base = Snapshots.inGame(Snapshots.ladybug(false, false), ghosts);
		return new GameSnapshot(base.status(), base.numLevel(), base.score(), base.nbrPlayers(), base.ladybugs().getFirst(), ghosts,
		        maze, false, LevelRendering.LINES_RENDERING, base.scoreMessages(), base.sounds());
	}

	/** Une pièce de 5 × 5 cases avec une gomme en (1, 1), une méga-gomme en (2, 2) et rien ailleurs. */
	private static MazeSnapshot roomWithPoints() {
		return Mazes.room(5, cell -> {
			if (cell.coordinate().equals(new Position(1, 1))) {
				return withPoint(cell, false);
			}
			return cell.coordinate().equals(new Position(2, 2)) ? withPoint(cell, true) : cell;
		});
	}

	@Test
	@DisplayName("Chaque gomme sur le sol devient un objet, au centre de sa case, et la méga-gomme est plus grosse")
	void eachPointBecomesASprite() {
		var sprites = FpsSprites.of(snapshot(roomWithPoints(), List.of()), EVERYTHING_VISIBLE);

		assertThat(sprites).hasSize(2);
		var point = sprites.stream().filter(s -> s.x() == 1.5).findFirst().orElseThrow();
		var mega = sprites.stream().filter(s -> s.x() == 2.5).findFirst().orElseThrow();
		assertThat(point.y()).isEqualTo(1.5);
		assertThat(mega.radius()).isGreaterThan(point.radius());
	}

	@Test
	@DisplayName("Un labyrinthe sans gomme ni fantôme ne donne aucun objet")
	void emptyMazeGivesNoSprite() {
		assertThat(FpsSprites.of(snapshot(Mazes.emptyRoom(5), List.of()), EVERYTHING_VISIBLE)).isEmpty();
	}

	@Test
	@DisplayName("Un fantôme est dessiné à sa case, de sa couleur ; effrayé, il est bleu")
	void ghostsHaveTheirColorOrBlueWhenScared() {
		var normal = ghost(GhostColor.RED, new Position(96, 96), GhostStatus.NORMAL, true, false);
		var scared = ghost(GhostColor.CYAN, new Position(144, 96), GhostStatus.SCARED, true, false);

		var sprites = FpsSprites.of(snapshot(Mazes.emptyRoom(5), List.of(normal, scared)), EVERYTHING_VISIBLE);

		assertThat(sprites).hasSize(2);
		assertThat(sprites.get(0).x()).isEqualTo(2.5);
		assertThat(sprites.get(0).y()).isEqualTo(2.5);
		assertThat(sprites.get(0).color()).isEqualTo(GhostPalette.of(GhostColor.RED));
		assertThat(sprites.get(0).kind()).isEqualTo(FpsRenderer.Kind.GHOST);
		assertThat(sprites.get(1).color().getBlue()).isGreaterThan(sprites.get(1).color().getRed());
		assertThat(sprites.get(1).color()).isNotEqualTo(GhostPalette.of(GhostColor.CYAN));
		assertThat(sprites.get(1).kind()).isEqualTo(FpsRenderer.Kind.SCARED_GHOST);
	}

	@Test
	@DisplayName("Les fantômes visibles sont ceux que le plan montre aussi : ni mangés, ni cachés par la lampe")
	void visibleGhostsAreThoseTheMapShows() {
		var near = ghost(GhostColor.RED, ORIGIN, GhostStatus.NORMAL, true, false);
		var far = ghost(GhostColor.PINK, FAR, GhostStatus.NORMAL, true, false);
		var dying = ghost(GhostColor.CYAN, ORIGIN, GhostStatus.DYING, true, true);
		var snapshot = snapshot(Mazes.emptyRoom(5), List.of(near, far, dying));

		assertThat(FpsSprites.visibleGhosts(snapshot, EVERYTHING_VISIBLE)).containsExactly(near, far);
		assertThat(FpsSprites.visibleGhosts(snapshot, LAMP_AT_ORIGIN)).containsExactly(near);
	}

	@Test
	@DisplayName("Un joueur sur un fantôme ne voit pas son propre sprite, mais celui des autres")
	void theFollowedGhostIsNotASprite() {
		var mine = ghost(GhostColor.RED, ORIGIN, GhostStatus.NORMAL, false, false);
		var other = new GhostSnapshot("Autre", GhostColor.PINK, FAR, ORIGIN, ORIGIN, GhostStatus.NORMAL, true, 3,
		        false, false, false, 0, MoveStyle.MOVE_DEFAULT, 0, null);
		var base = snapshot(Mazes.emptyRoom(5), List.of(mine, other));
		var photo = new GameSnapshot(base.status(), base.numLevel(), base.score(), base.nbrPlayers(),
		        List.of(base.ladybugs().getFirst()), List.of(mine, other), base.maze(), false,
		        base.levelRendering(), base.scoreMessages(), base.sounds(), base.lives(),
		        new Viewpoint.Remote("Ghost", List.of()));

		assertThat(FpsSprites.of(photo, EVERYTHING_VISIBLE)).hasSize(1);
		assertThat(FpsSprites.of(base, EVERYTHING_VISIBLE)).hasSize(2);
	}

	@Test
	@DisplayName("Seuls les statuts « effrayé » et « clignotant » comptent comme de la peur")
	void onlyScaredAndFlashingGhostsAreScared() {
		assertThat(FpsSprites.isScared(ghost(GhostColor.RED, ORIGIN, GhostStatus.SCARED, true, false))).isTrue();
		assertThat(FpsSprites.isScared(ghost(GhostColor.RED, ORIGIN, GhostStatus.FLASH, true, false))).isTrue();
		assertThat(FpsSprites.isScared(ghost(GhostColor.RED, ORIGIN, GhostStatus.NORMAL, true, false))).isFalse();
	}

	@Test
	@DisplayName("Un fantôme qui vient d'être mangé n'est plus dessiné")
	void dyingGhostIsNotDrawn() {
		var dying = ghost(GhostColor.RED, ORIGIN, GhostStatus.DYING, true, true);

		assertThat(FpsSprites.of(snapshot(Mazes.emptyRoom(5), List.of(dying)), EVERYTHING_VISIBLE)).isEmpty();
	}

	@Test
	@DisplayName("En mode lampe, un fantôme de l'ordinateur loin de Ladybug est caché, un proche est vu")
	void lampHidesFarGhosts() {
		var near = ghost(GhostColor.RED, ORIGIN, GhostStatus.NORMAL, true, false);
		var far = ghost(GhostColor.PINK, FAR, GhostStatus.NORMAL, true, false);

		var sprites = FpsSprites.of(snapshot(Mazes.emptyRoom(5), List.of(near, far)), LAMP_AT_ORIGIN);

		assertThat(sprites).extracting(Sprite::color).containsExactly(GhostPalette.of(GhostColor.RED));
	}

	@Test
	@DisplayName("En mode lampe, un fantôme joué par un humain est toujours vu")
	void lampNeverHidesHumanGhosts() {
		var human = ghost(GhostColor.RED, FAR, GhostStatus.NORMAL, false, false);

		assertThat(FpsSprites.of(snapshot(Mazes.emptyRoom(5), List.of(human)), LAMP_AT_ORIGIN)).hasSize(1);
	}

	@Test
	@DisplayName("En mode lampe, seules les gommes dans le cercle de lumière sont vues")
	void lampHidesFarPoints() {
		var maze = Mazes.room(5, cell -> {
			var corner = cell.coordinate().equals(new Position(0, 0)) || cell.coordinate().equals(new Position(4, 4));
			return corner ? withPoint(cell, false) : cell;
		});

		var sprites = FpsSprites.of(snapshot(maze, List.of()), LAMP_AT_ORIGIN);

		assertThat(sprites).extracting(Sprite::x).containsExactly(0.5);
	}

	@Test
	@DisplayName("Une gomme dans une zone cachée non révélée n'est pas dessinée")
	void unrevealedHiddenZonePointsAreNotDrawn() {
		var hidden = new MazeSnapshot(1, 5, 5, Mazes.room(5, cell -> withPoint(cell, false)).cells(), List.of(),
		        Set.of(new Position(2, 2)));

		var sprites = FpsSprites.of(snapshot(hidden, List.of()), NOBODY_NEAR_THE_HIDDEN_ZONE);

		assertThat(sprites).hasSize(24).noneMatch(s -> s.x() == 2.5 && s.y() == 2.5);
	}
}
