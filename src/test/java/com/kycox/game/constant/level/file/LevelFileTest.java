package com.kycox.game.constant.level.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.Position;

class LevelFileTest {
	private static LevelFile level(List<String> rows, List<TeleportPair> teleports) {
		return new LevelFile("test", rows, new Position(1, 1), new Position(2, 1), teleports, List.of(),
		        List.of(), List.of(), 0);
	}

	private static LevelFile small() {
		return level(List.of("#####", "#.o.#", "#####"), List.of());
	}

	@Test
	@DisplayName("la taille vient de la grille")
	void sizeComesFromGrid() {
		assertThat(small().width()).isEqualTo(5);
		assertThat(small().height()).isEqualTo(3);
	}

	@Test
	@DisplayName("une grille vide est refusée")
	void emptyGridIsRejected() {
		assertThatThrownBy(() -> level(List.of(), List.of())).isInstanceOf(IllegalArgumentException.class)
		        .hasMessageContaining("pas de grille");
	}

	@Test
	@DisplayName("une ligne plus courte est refusée, avec son numéro")
	void raggedGridIsRejected() {
		assertThatThrownBy(() -> level(List.of("#####", "#.#"), List.of()))
		        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("ligne 2");
	}

	@Test
	@DisplayName("on lit les cases et on repère les murs")
	void readsCells() {
		var level = small();
		assertThat(level.cellAt(new Position(2, 1))).isEqualTo(LevelFile.MEGA_GUM);
		assertThat(level.isWall(new Position(0, 0))).isTrue();
		assertThat(level.isWall(new Position(1, 1))).isFalse();
		assertThat(level.isInside(new Position(4, 2))).isTrue();
		assertThat(level.isInside(new Position(5, 0))).isFalse();
		assertThat(level.isInside(new Position(0, -1))).isFalse();
	}

	@Test
	@DisplayName("les méga-gommes sont trouvées dans la grille")
	void findsMegaGums() {
		var level = level(List.of("o...o", "#...#", "o...o"), List.of());
		assertThat(level.megaGums()).containsExactly(new Position(0, 0), new Position(4, 0), new Position(0, 2),
		        new Position(4, 2));
	}

	@Test
	@DisplayName("une paire de téléporteurs marche dans les deux sens")
	void teleportPairGoesBothWays() {
		var level = level(List.of("#####", "#...#", "#####"),
		        List.of(new TeleportPair(new Position(0, 1), new Position(4, 1))));
		assertThat(level.teleportMap()).containsEntry(new Position(0, 1), new Position(4, 1))
		        .containsEntry(new Position(4, 1), new Position(0, 1)).hasSize(2);
	}

	@Test
	@DisplayName("la liste de lignes ne peut pas être modifiée de l'extérieur")
	void rowsAreCopied() {
		var rows = new java.util.ArrayList<>(List.of("###", "#.#"));
		var level = level(rows, List.of());
		rows.add("###");
		assertThat(level.height()).isEqualTo(2);
	}
}
