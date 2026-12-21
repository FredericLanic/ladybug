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
package com.kycox.game.snapshot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.tools.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Photo de la partie : le Ladybug du joueur et la vue à la première personne")
class GameSnapshotTest {

	private static final Position ORIGIN = new Position(0, 0);

	@Test
	@DisplayName("le Ladybug suivi est celui du joueur, même placé après un Ladybug de l'ordinateur")
	void followsTheHumanLadybug() {
		var photo = photo(List.of(computed("Ladybug"), human("Pickle", LadybugStatus.NORMAL)));

		assertThat(photo.playerLadybug()).map(LadybugSnapshot::name).contains("Pickle");
	}

	@Test
	@DisplayName("un joueur mort laisse la place à un joueur encore en jeu")
	void prefersAHumanStillInPlay() {
		var photo = photo(List.of(human("Ladybug", LadybugStatus.DEAD), human("Pickle", LadybugStatus.NORMAL)));

		assertThat(photo.playerLadybug()).map(LadybugSnapshot::name).contains("Pickle");
	}

	@Test
	@DisplayName("tous les joueurs morts : le premier d'entre eux ; aucun joueur : le premier du groupe")
	void fallsBackToTheFirst() {
		assertThat(photo(List.of(computed("Ladybug"), human("Pickle", LadybugStatus.DEAD))).playerLadybug()).map(LadybugSnapshot::name)
		        .contains("Pickle");
		assertThat(photo(List.of(computed("Ladybug"), computed("Pickle"))).playerLadybug()).map(LadybugSnapshot::name)
		        .contains("Ladybug");
	}

	@Test
	@DisplayName("un joueur seul sur un Ladybug a droit à la première personne")
	void aLonePlayerMayUseTheFirstPersonView() {
		assertThat(photo(List.of(human("Ladybug", LadybugStatus.NORMAL))).allowsFirstPersonView()).isTrue();
		assertThat(photo(List.of(human("Ladybug", LadybugStatus.NORMAL), computed("Pickle")), ghost(true))
		        .allowsFirstPersonView()).isTrue();
	}

	@Test
	@DisplayName("deux joueurs, ou un joueur sur un fantôme : vue du dessus seulement")
	void otherGamesStayInTheTopView() {
		assertThat(photo(List.of(human("Ladybug", LadybugStatus.NORMAL), human("Pickle", LadybugStatus.NORMAL)))
		        .allowsFirstPersonView()).isFalse();
		assertThat(photo(List.of(human("Ladybug", LadybugStatus.NORMAL)), ghost(false)).allowsFirstPersonView())
		        .isFalse();
	}

	@Test
	@DisplayName("un joueur seul sur un fantôme a aussi droit à la première personne")
	void aLonePlayerOnAGhostMayUseTheFirstPersonView() {
		var photo = photo(List.of(computed("Ladybug")), ghost(false));

		assertThat(photo.allowsFirstPersonView()).isTrue();
		assertThat(photo.followedCharacter()).contains(new FollowedCharacter("Krok", ORIGIN, ORIGIN, true));
	}

	@Test
	@DisplayName("en réseau, chaque poste suit son personnage, même à plusieurs joueurs, Ladybug ou fantôme")
	void everyOnlineStationFollowsItsOwnCharacter() {
		var team = List.of(human("Ladybug", LadybugStatus.NORMAL), human("Pickle", LadybugStatus.NORMAL));
		var asLadybug = seenBy("Pickle", team, ghost(false));
		var asGhost = seenBy("Krok", team, ghost(false));

		assertThat(asLadybug.followedCharacter()).map(FollowedCharacter::name).contains("Pickle");
		assertThat(asLadybug.followedCharacter()).map(FollowedCharacter::ghost).contains(false);
		assertThat(asGhost.followedCharacter()).map(FollowedCharacter::ghost).contains(true);
		assertThat(asGhost.allowsFirstPersonView()).isTrue();
	}

	@Test
	@DisplayName("en réseau, un personnage absent de la photo ne donne pas de caméra")
	void aMissingCharacterGivesNoCamera() {
		assertThat(seenBy("Fantome", List.of(human("Ladybug", LadybugStatus.NORMAL))).followedCharacter()).isEmpty();
	}

	@Test
	@DisplayName("en réseau, le Ladybug suivi est celui du poste tant qu'il est en jeu")
	void followsTheOwnLadybugOnline() {
		var playing = seenBy("Pickle", human("Ladybug", LadybugStatus.NORMAL), human("Pickle", LadybugStatus.NORMAL));
		var out = seenBy("Pickle", human("Ladybug", LadybugStatus.NORMAL), human("Pickle", LadybugStatus.DEAD));

		assertThat(playing.playerLadybug()).map(LadybugSnapshot::name).contains("Pickle");
		assertThat(out.playerLadybug()).map(LadybugSnapshot::name).contains("Ladybug");
	}

	@Test
	@DisplayName("aucun Ladybug visible : rien à suivre, et pas de vue à la première personne")
	void toleratesAPhotoWithoutLadybug() {
		var photo = photo(List.of());

		assertThat(photo.playerLadybug()).isEmpty();
		assertThat(photo.allowsFirstPersonView()).isFalse();
	}

	@Test
	@DisplayName("un spectateur en réseau ne prend pas la vue d'un autre")
	void aSpectatorHasNoFirstPersonView() {
		assertThat(seenBy(null, human("Ladybug", LadybugStatus.NORMAL)).allowsFirstPersonView()).isFalse();
		assertThat(seenBy("Fantome", human("Ladybug", LadybugStatus.NORMAL)).allowsFirstPersonView()).isFalse();
		assertThat(seenBy("Ladybug", human("Ladybug", LadybugStatus.NORMAL)).allowsFirstPersonView()).isTrue();
	}

	@Test
	@DisplayName("les vies sont celles des joueurs, Ladybug puis fantômes")
	void countsTheLivesOfThePlayers() {
		var photo = photo(List.of(human("Ladybug", LadybugStatus.NORMAL), computed("Pickle")), ghost(false));

		assertThat(photo.lives()).containsExactly(new LivesSnapshot.OfLadybug("Ladybug", LadybugColor.BLUE, 3),
		        new LivesSnapshot.OfGhost("Krok", GhostColor.RED, 3));
	}

	private static GameSnapshot seenBy(String character, LadybugSnapshot... ladybugs) {
		return seenBy(character, List.of(ladybugs));
	}

	private static GameSnapshot seenBy(String character, List<LadybugSnapshot> ladybugs, GhostSnapshot... ghosts) {
		var local = photo(ladybugs, ghosts);
		return new GameSnapshot(local.status(), 1, 0, 1, local.ladybugs(), local.ghosts(), local.maze(), false,
		        local.levelRendering(), List.of(), List.of(), local.lives(), new Viewpoint.Remote(character, List.of()));
	}

	private static GameSnapshot photo(List<LadybugSnapshot> ladybugs, GhostSnapshot... ghosts) {
		return new GameSnapshot(GameStatus.IN_GAME, 1, 0, 1, ladybugs, Arrays.asList(ghosts),
		        new MazeSnapshot(0, 0, 0, List.of()), false, LevelRendering.getDefaultLevelRendering(), List.of(),
		        List.of());
	}

	private static LadybugSnapshot human(String name, LadybugStatus status) {
		return ladybug(name, status, true);
	}

	private static LadybugSnapshot computed(String name) {
		// en partie, les vies d'un Ladybug de l'ordinateur ne comptent pas face à un joueur
		return ladybug(name, LadybugStatus.NORMAL, false);
	}

	private static LadybugSnapshot ladybug(String name, LadybugStatus status, boolean countsLives) {
		return new LadybugSnapshot(name, LadybugColor.BLUE, ORIGIN, ORIGIN, ORIGIN,
		        status, 3, false, 0, false, false, 0, false, countsLives);
	}

	private static GhostSnapshot ghost(boolean computed) {
		return new GhostSnapshot("Krok", GhostColor.RED, ORIGIN, ORIGIN, ORIGIN, GhostStatus.NORMAL, computed, 3,
		        false, false, false, 0, null, 0, null);
	}

	@Test
	void anotherStatusChangesNothingElse() {
		var original = photo(List.of(human("Ladybug", LadybugStatus.NORMAL)));

		var asked = original.withStatus(GameStatus.ASK_FORCE_END_GAME);

		assertThat(asked.status()).isEqualTo(GameStatus.ASK_FORCE_END_GAME);
		assertThat(asked).isEqualTo(new GameSnapshot(GameStatus.ASK_FORCE_END_GAME, original.numLevel(),
		        original.score(), original.nbrPlayers(), original.ladybugs(), original.ghosts(), original.maze(),
		        original.litLampMode(), original.levelRendering(), original.scoreMessages(), original.sounds(),
		        original.lives(), original.viewpoint()));
		assertThat(original.status()).isEqualTo(GameStatus.IN_GAME);
	}
}
